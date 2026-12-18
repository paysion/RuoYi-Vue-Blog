package com.ruoyi.blog.article.service.impl;

import com.ruoyi.blog.article.domain.BlogArticleFolder;
import com.ruoyi.blog.article.domain.dto.ArticleFolderTreeDTO;
import com.ruoyi.blog.article.mapper.BlogArticleFolderMapper;
import com.ruoyi.blog.article.mapper.BlogArticleMapper;
import com.ruoyi.blog.article.service.IBlogArticleFolderService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class BlogArticleFolderServiceImpl implements IBlogArticleFolderService
{
    private static final long ROOT_PARENT_ID = 0L;
    private static final int MAX_NAME_LENGTH = 50;
    private static final String DEFAULT_ICON = "el-icon-folder";
    private static final String DEFAULT_COLOR = "#4a7c74";
    private static final List<String> SUPPORTED_ICONS = Arrays.asList(
            "el-icon-folder",
            "el-icon-folder-opened",
            "el-icon-document",
            "el-icon-document-copy",
            "el-icon-notebook-2",
            "el-icon-collection",
            "el-icon-data-analysis",
            "el-icon-edit-outline",
            "el-icon-star-off",
            "el-icon-tickets"
    );
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final BlogArticleFolderMapper folderMapper;
    private final BlogArticleMapper articleMapper;

    @Override
    public ArticleFolderTreeDTO getFolderTree(Long userId)
    {
        List<BlogArticleFolder> folders = folderMapper.selectFoldersByUserId(userId);
        Map<Long, Integer> directCounts = new HashMap<>();
        for (BlogArticleFolder count : folderMapper.selectDirectArticleCounts(userId))
        {
            if (count.getId() != null)
            {
                directCounts.put(count.getId(), count.getDirectArticleCount() == null ? 0 : count.getDirectArticleCount());
            }
        }

        Map<Long, BlogArticleFolder> indexed = new LinkedHashMap<>();
        for (BlogArticleFolder folder : folders)
        {
            folder.setChildren(new ArrayList<>());
            folder.setDirectArticleCount(directCounts.getOrDefault(folder.getId(), 0));
            folder.setArticleCount(folder.getDirectArticleCount());
            indexed.put(folder.getId(), folder);
        }

        List<BlogArticleFolder> roots = new ArrayList<>();
        for (BlogArticleFolder folder : folders)
        {
            BlogArticleFolder parent = indexed.get(folder.getParentId());
            if (parent == null || Objects.equals(parent.getId(), folder.getId()))
            {
                roots.add(folder);
            }
            else
            {
                parent.getChildren().add(folder);
            }
        }
        roots.forEach(this::fillArticleCount);

        ArticleFolderTreeDTO result = new ArticleFolderTreeDTO();
        result.setFolders(roots);
        result.setAllCount(defaultLong(folderMapper.countAllArticles(userId)));
        result.setUnfiledCount(defaultLong(folderMapper.countUnfiledArticles(userId)));
        return result;
    }

    @Override
    @Transactional
    public BlogArticleFolder createFolder(BlogArticleFolder folder, Long userId)
    {
        String name = validateName(folder.getName());
        Long parentId = normalizeParentId(folder.getParentId());
        BlogArticleFolder parent = validateParent(parentId, userId);
        validateUniqueName(name, parentId, null, userId);

        folder.setUserId(userId);
        folder.setName(name);
        folder.setParentId(parentId);
        folder.setAncestors(parent == null ? "0" : parent.getAncestors() + "," + parent.getId());
        folder.setSortOrder(folder.getSortOrder() == null ? 0 : folder.getSortOrder());
        folder.setIcon(normalizeIcon(folder.getIcon(), DEFAULT_ICON));
        folder.setColor(normalizeColor(folder.getColor(), DEFAULT_COLOR));
        folder.setCreateTime(DateUtils.getNowDate());
        folder.setUpdateTime(DateUtils.getNowDate());
        folderMapper.insertFolder(folder);
        return folder;
    }

    @Override
    @Transactional
    public boolean updateFolder(BlogArticleFolder request, Long userId)
    {
        if (request.getId() == null)
        {
            throw new ServiceException("文件夹ID不能为空");
        }
        BlogArticleFolder existing = requireOwnedFolder(request.getId(), userId);
        String name = validateName(request.getName());
        Long parentId = normalizeParentId(request.getParentId());
        validateUniqueName(name, parentId, existing.getId(), userId);

        if (Objects.equals(parentId, existing.getId()))
        {
            throw new ServiceException("文件夹不能移动到自身下面");
        }
        BlogArticleFolder parent = validateParent(parentId, userId);
        if (parent != null && containsId(parent.getAncestors(), existing.getId()))
        {
            throw new ServiceException("文件夹不能移动到自己的子文件夹下面");
        }

        String oldSelfPath = existing.getAncestors() + "," + existing.getId();
        String newAncestors = parent == null ? "0" : parent.getAncestors() + "," + parent.getId();
        String newSelfPath = newAncestors + "," + existing.getId();

        existing.setName(name);
        existing.setParentId(parentId);
        existing.setAncestors(newAncestors);
        existing.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        existing.setIcon(normalizeIcon(request.getIcon(), existing.getIcon()));
        existing.setColor(normalizeColor(request.getColor(), existing.getColor()));
        existing.setUpdateTime(DateUtils.getNowDate());
        folderMapper.updateFolder(existing);

        if (!Objects.equals(oldSelfPath, newSelfPath))
        {
            for (BlogArticleFolder candidate : folderMapper.selectFoldersByUserId(userId))
            {
                if (Objects.equals(candidate.getId(), existing.getId()))
                {
                    continue;
                }
                String ancestors = candidate.getAncestors();
                if (Objects.equals(ancestors, oldSelfPath) || startsWithPath(ancestors, oldSelfPath))
                {
                    candidate.setAncestors(newSelfPath + ancestors.substring(oldSelfPath.length()));
                    candidate.setUpdateTime(DateUtils.getNowDate());
                    folderMapper.updateFolder(candidate);
                }
            }
        }
        return true;
    }

    @Override
    @Transactional
    public boolean deleteFolder(Long id, Long userId)
    {
        BlogArticleFolder target = requireOwnedFolder(id, userId);
        List<Long> folderIds = new ArrayList<>();
        folderIds.add(target.getId());
        for (BlogArticleFolder folder : folderMapper.selectFoldersByUserId(userId))
        {
            if (!Objects.equals(folder.getId(), target.getId()) && containsId(folder.getAncestors(), target.getId()))
            {
                folderIds.add(folder.getId());
            }
        }
        articleMapper.updateArticleFolder(null, null, userId, folderIds);
        folderMapper.deleteFolderByIds(folderIds, userId);
        return true;
    }

    @Override
    public boolean folderBelongsToUser(Long folderId, Long userId)
    {
        if (folderId == null || folderId <= 0)
        {
            return true;
        }
        BlogArticleFolder folder = folderMapper.selectFolderById(folderId);
        return folder != null && Objects.equals(folder.getUserId(), userId);
    }

    @Override
    @Transactional
    public int moveArticles(Long[] articleIds, Long folderId, Long userId)
    {
        if (articleIds == null || articleIds.length == 0)
        {
            throw new ServiceException("请选择要移动的文章");
        }
        Long normalizedFolderId = folderId == null || folderId <= 0 ? null : folderId;
        if (normalizedFolderId != null && !folderBelongsToUser(normalizedFolderId, userId))
        {
            throw new ServiceException("目标文件夹不存在或无权使用");
        }
        return articleMapper.updateArticleFolder(articleIds, normalizedFolderId, userId, null);
    }

    private void fillArticleCount(BlogArticleFolder folder)
    {
        int total = folder.getDirectArticleCount() == null ? 0 : folder.getDirectArticleCount();
        for (BlogArticleFolder child : folder.getChildren())
        {
            fillArticleCount(child);
            total += child.getArticleCount() == null ? 0 : child.getArticleCount();
        }
        folder.setArticleCount(total);
    }

    private BlogArticleFolder requireOwnedFolder(Long id, Long userId)
    {
        BlogArticleFolder folder = folderMapper.selectFolderById(id);
        if (folder == null || !Objects.equals(folder.getUserId(), userId))
        {
            throw new ServiceException("文件夹不存在或无权操作");
        }
        return folder;
    }

    private BlogArticleFolder validateParent(Long parentId, Long userId)
    {
        if (parentId == null || parentId == ROOT_PARENT_ID)
        {
            return null;
        }
        return requireOwnedFolder(parentId, userId);
    }

    private String validateName(String value)
    {
        String name = value == null ? "" : value.trim();
        if (!StringUtils.hasText(name))
        {
            throw new ServiceException("文件夹名称不能为空");
        }
        if (name.length() > MAX_NAME_LENGTH)
        {
            throw new ServiceException("文件夹名称不能超过" + MAX_NAME_LENGTH + "个字符");
        }
        return name;
    }

    private String normalizeIcon(String value, String fallback)
    {
        String icon = StringUtils.hasText(value) ? value.trim() : fallback;
        if (!StringUtils.hasText(icon))
        {
            icon = DEFAULT_ICON;
        }
        if (!SUPPORTED_ICONS.contains(icon))
        {
            throw new ServiceException("不支持的文件夹图标");
        }
        return icon;
    }

    private String normalizeColor(String value, String fallback)
    {
        String color = StringUtils.hasText(value) ? value.trim() : fallback;
        if (!StringUtils.hasText(color))
        {
            color = DEFAULT_COLOR;
        }
        if (!HEX_COLOR.matcher(color).matches())
        {
            throw new ServiceException("文件夹颜色格式不正确");
        }
        return color.toLowerCase();
    }

    private void validateUniqueName(String name, Long parentId, Long excludeId, Long userId)
    {
        if (defaultLong(folderMapper.countSameName(userId, parentId, name, excludeId)) > 0)
        {
            throw new ServiceException("同一层级下已存在同名文件夹");
        }
    }

    private Long normalizeParentId(Long parentId)
    {
        return parentId == null || parentId < 0 ? ROOT_PARENT_ID : parentId;
    }

    private boolean containsId(String ancestors, Long id)
    {
        if (!StringUtils.hasText(ancestors) || id == null)
        {
            return false;
        }
        return ("," + ancestors + ",").contains("," + id + ",");
    }

    private boolean startsWithPath(String value, String path)
    {
        return value != null && value.startsWith(path + ",");
    }

    private Long defaultLong(Long value)
    {
        return value == null ? 0L : value;
    }
}
