package com.ruoyi.blog.article.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.blog.article.domain.BlogArticle;
import com.ruoyi.blog.article.domain.BlogArticleFolder;
import com.ruoyi.blog.article.domain.dto.ArticleStatisticsDTO;
import com.ruoyi.blog.article.domain.dto.BlogArticleInteractionDTO;
import com.ruoyi.blog.article.domain.dto.BlogHomeFeedDTO;
import com.ruoyi.blog.article.domain.dto.MigrateArticleDTO;
import com.ruoyi.blog.article.domain.dto.UserProfileDTO;
import com.ruoyi.blog.article.domain.vo.BlogArticleSearchVO;
import com.ruoyi.blog.article.domain.vo.BlogTagVO;
import com.ruoyi.blog.article.mapper.ArticleTagRelationMapper;
import com.ruoyi.blog.article.mapper.BlogArticleMapper;
import com.ruoyi.blog.article.mapper.BlogArticleFolderMapper;
import com.ruoyi.blog.article.service.IBlogArticleService;
import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.blog.notification.service.IBlogNotificationService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.blog.common.BlogUrlUtils;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class BlogArticleServiceImpl implements IBlogArticleService {
    private static final int SEARCH_EXCERPT_LENGTH = 150;
    private static final int SEARCH_EXCERPT_LEAD = 45;
    private static final Pattern FRACTION_PATTERN = Pattern.compile("\\\\d?frac\\{([^{}]*)\\}\\{([^{}]*)\\}");

    @Autowired
    private BlogArticleMapper blogArticleMapper;
    @Autowired
    private BlogUrlUtils blogUrlUtils;
    @Autowired
    private ArticleTagRelationMapper articleTagRelationMapper;
    @Autowired
    private ImageStorageService imageStorageService;
    @Autowired
    private BlogArticleFolderMapper blogArticleFolderMapper;
    @Autowired
    private IBlogNotificationService notificationService;

    @Override
    public BlogArticle selectBlogArticleById(Long id) {
        BlogArticle article = blogArticleMapper.selectBlogArticleById(id);
        blogUrlUtils.processUrls(article);
        return article;
    }

    @Override
    public BlogArticle getArticleForEdit(Long id) {
        BlogArticle article = selectBlogArticleById(id);
        if (article == null) {
            return null;
        }
        // 挂上标签供编辑页回填（与 getArticlePage 的标签查询方式保持一致）
        List<BlogTagVO> tags = articleTagRelationMapper.selectTagsByArticleIds(List.of(id));
        if (tags == null) {
            tags = List.of();
        }
        article.setTags(tags);
        article.setTagIds(tags.stream().map(BlogTagVO::getId).toList());
        return article;
    }

    @Override
    public List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle) {
        List<BlogArticle> list = blogArticleMapper.selectBlogArticleList(blogArticle);
        list.forEach(blogUrlUtils::processUrls);
        return list;
    }

    @Override
    public int insertBlogArticle(BlogArticle blogArticle) {
        blogArticle.setCreateTime(DateUtils.getNowDate());
        return blogArticleMapper.insertBlogArticle(blogArticle);
    }

    @Override
    public int updateBlogArticle(BlogArticle blogArticle) {
        blogArticle.setUpdateTime(DateUtils.getNowDate());
        return blogArticleMapper.updateBlogArticle(blogArticle);
    }

    @Override
    public int deleteBlogArticleByIds(Long[] ids) {
        return blogArticleMapper.deleteBlogArticleByIds(ids);
    }

    @Override
    public int deleteBlogArticleById(Long id) {
        return blogArticleMapper.deleteBlogArticleById(id);
    }

    /**
     * 分页查询博客文章
     * @param pageNum 当前页
     * @param pageSize 每页条数
     * @param categoryId 分类id
     * @param status 状态
     * @return PageInfo<BlogArticle>
     */
    @Override
    public PageInfo<BlogArticle> getArticlePage(Integer pageNum, Integer pageSize, Long categoryId,
                                                String status, Long userId, String title) {
        PageHelper.startPage(pageNum, pageSize);
        List<BlogArticle> list = blogArticleMapper.selectArticlePage(status, categoryId, userId, title);
        // 查询标签 根据文章ids查询博客标签
        Map<Long, List<BlogTagVO>> tagMap = new HashMap<>();
        List<Long> ids = list.stream().map(BlogArticle::getId).toList();
        if (!ids.isEmpty()) {
            List<BlogTagVO> blogTagVOS = articleTagRelationMapper.selectTagsByArticleIds(ids);
            tagMap = blogTagVOS.stream()
                    .collect(Collectors.groupingBy(BlogTagVO::getArticleId));
        }
        for (BlogArticle article : list) {
            List<BlogTagVO> tags = tagMap.getOrDefault(article.getId(), List.of());
            if (tags != null) {
                article.setTags(tags);
                List<Long> tagIds = tags.stream().map(BlogTagVO::getId).toList();
                article.setTagIds(tagIds);
            }
            blogUrlUtils.processUrls(article);
        }
        //list.forEach(blogUrlUtils::processUrls);
        return new PageInfo<>(list);
    }

    @Override
    public BlogArticle getArticleWithAuthor(Long id) {
        BlogArticle article = blogArticleMapper.selectArticleWithAuthor(id);
        if (article == null) return null;
        if ("1".equals(article.getStatus())) return null;
        blogUrlUtils.processUrls(article);
        List<BlogTagVO> tags = articleTagRelationMapper.selectTagsByArticleIds(List.of(article.getId()));
        article.setTags(tags);
        return article;
    }

    /**
     * 统计文章数量，标签，评论数量
     * @param id 用户id
     * @return 文章统计DTO
     */
    @Override
    public ArticleStatisticsDTO getStatistics(Long id) {
        return blogArticleMapper.selectStatistics(id);
    }

    @Override
    public PageInfo<BlogArticle> getUserArticles(Long userId,
                                                 Integer pageNum,
                                                 Integer pageSize,
                                                 String status,
                                                 Long folderId,
                                                 boolean includeChildren,
                                                 String keyword) {
        PageHelper.startPage(pageNum, pageSize);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        List<BlogArticle> list = blogArticleMapper.selectUserArticles(
                userId, status, folderId, includeChildren, normalizedKeyword);
        list.forEach(blogUrlUtils::processUrls);
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<BlogArticleSearchVO> searchPublishedArticles(String keyword, String categoryCode,
                                                                 Integer pageNum, Integer pageSize) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        int safePageNum = Math.max(1, pageNum == null ? 1 : pageNum);
        int safePageSize = Math.max(1, Math.min(pageSize == null ? 10 : pageSize, 20));
        String normalizedCategory = categoryCode == null ? null : categoryCode.trim();
        if (normalizedCategory != null && normalizedCategory.isEmpty()) {
            normalizedCategory = null;
        }

        String keywordLike = escapeLike(normalizedKeyword);
        PageHelper.startPage(safePageNum, safePageSize);
        List<BlogArticleSearchVO> list = blogArticleMapper.searchPublishedArticles(
                normalizedKeyword, keywordLike, normalizedCategory);
        attachSearchTagsAndUrls(list);
        for (BlogArticleSearchVO item : list) {
            item.setExcerpt(buildSearchExcerpt(item.getContent(), item.getSummary(), normalizedKeyword));
            item.setContent(null);
        }
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<BlogArticle> getFavoriteArticles(Long userId, Integer pageNum, Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<BlogArticle> list = blogArticleMapper.selectFavoriteArticles(userId);
        attachTagsAndUrls(list);
        return new PageInfo<>(list);
    }

    /**
     * 获取用户个人主页聚合数据（资料 + 统计 + 文章分类/标签聚合）
     *
     * @param userId 用户ID
     * @return 个人主页聚合DTO
     */
    @Override
    public UserProfileDTO getUserProfile(Long userId) {
        UserProfileDTO dto = new UserProfileDTO();
        dto.setUser(blogArticleMapper.selectUserProfile(userId));
        dto.setStatistics(blogArticleMapper.selectStatistics(userId));
        dto.setCategories(blogArticleMapper.selectCategoryCount(userId, "0"));
        dto.setTags(blogArticleMapper.selectTagCount(userId, "0"));
        return dto;
    }

    /**
     * 新增文章
     * @param article 文章
     * @param userId 作者id
     * @return boolean
     */
    @Override
    @Transactional
    public boolean saveArticle(BlogArticle article, Long userId) {
        article.setFolderId(normalizeFolderId(article.getFolderId(), userId));
        article.setUserId(userId);
        article.setCover(normalizeCover(article.getCover()));
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setCommentCount(0L);
        article.setCreateTime(new Date());
        article.setUpdateTime(new Date());
        System.out.println("insert前：" + article.getId());

        int i = blogArticleMapper.insertBlogArticle(article);

        System.out.println("insert后：" + article.getId());
        saveArticleTags(article);
        return i > 0;
    }

    /**
     * 修改文章
     * @param article 文章
     * @return boolean
     */
    @Override
    @Transactional
    public boolean updateArticle(BlogArticle article, Long ownerId) {
        article.setUpdateTime(new Date());
        article.setCover(normalizeCover(article.getCover()));
        Long folderId = normalizeFolderId(article.getFolderId(), ownerId);
        articleTagRelationMapper.deleteArticleTagRelationByArticleId(article.getId());
        // 关联修改标签
        saveArticleTags(article);
        boolean updated = blogArticleMapper.updateBlogArticle(article) > 0;
        blogArticleMapper.updateArticleFolder(
                new Long[]{article.getId()}, folderId, ownerId, null);
        return updated;
    }

    @Override
    @Transactional
    public boolean deleteArticles(Long[] ids, Long userId, boolean manageAll) {
        return blogArticleMapper.softDeleteByIds(ids, manageAll ? null : userId) > 0;
    }

    @Override
    @Transactional
    public void incrementViewCount(Long id) {
        blogArticleMapper.incrementViewCount(id);
    }

    @Override
    @Transactional
    public BlogArticleInteractionDTO getInteraction(Long articleId, Long userId) {
        assertPublishedArticle(articleId);
        BlogArticleInteractionDTO interaction = new BlogArticleInteractionDTO();
        interaction.setLiked(blogArticleMapper.existsArticleLike(articleId, userId) > 0);
        interaction.setFavorited(blogArticleMapper.existsArticleFavorite(articleId, userId) > 0);
        interaction.setLikeCount(blogArticleMapper.countArticleLikes(articleId));
        interaction.setFavoriteCount(blogArticleMapper.countArticleFavorites(articleId));
        return interaction;
    }

    @Override
    @Transactional
    public BlogArticleInteractionDTO toggleLike(Long articleId, Long userId) {
        BlogArticle article = requirePublishedArticle(articleId);
        // Do not use the affected row count of INSERT ... ON DUPLICATE KEY UPDATE
        // to decide whether the relation existed: some MySQL drivers report 1
        // even when the duplicate row is unchanged.
        if (blogArticleMapper.existsArticleLike(articleId, userId) > 0) {
            blogArticleMapper.deleteArticleLike(articleId, userId);
            blogArticleMapper.decrementLikeCount(articleId);
        } else {
            blogArticleMapper.insertArticleLike(articleId, userId);
            blogArticleMapper.incrementLikeCount(articleId);
            notificationService.createNotification(
                    article.getUserId(),
                    userId,
                    "ARTICLE_LIKE",
                    "article",
                    String.valueOf(articleId),
                    articleId,
                    null,
                    "赞了你的文章《" + excerpt(article.getTitle(), 32) + "》"
            );
        }
        return getInteraction(articleId, userId);
    }

    @Override
    @Transactional
    public BlogArticleInteractionDTO toggleFavorite(Long articleId, Long userId) {
        BlogArticle article = requirePublishedArticle(articleId);
        if (blogArticleMapper.existsArticleFavorite(articleId, userId) > 0) {
            blogArticleMapper.deleteArticleFavorite(articleId, userId);
        } else {
            blogArticleMapper.insertArticleFavorite(articleId, userId);
            notificationService.createNotification(
                    article.getUserId(),
                    userId,
                    "ARTICLE_FAVORITE",
                    "article",
                    String.valueOf(articleId),
                    articleId,
                    null,
                    "收藏了你的文章《" + excerpt(article.getTitle(), 32) + "》"
            );
        }
        return getInteraction(articleId, userId);
    }

    @Override
    public BlogHomeFeedDTO getHomeFeed(int latestLimit, int popularLimit) {
        int safeLatestLimit = Math.max(1, Math.min(latestLimit, 20));
        int safePopularLimit = Math.max(1, Math.min(popularLimit, 20));
        BlogHomeFeedDTO feed = new BlogHomeFeedDTO();
        feed.setTotalArticles(blogArticleMapper.countPublishedArticles());
        feed.setLatestArticles(blogArticleMapper.selectLatestPublished(safeLatestLimit));
        feed.setPopularArticles(blogArticleMapper.selectPopularPublished(safePopularLimit));
        attachTagsAndUrls(feed.getLatestArticles());
        attachTagsAndUrls(feed.getPopularArticles());
        return feed;
    }

    @Override
    public String uploadImage(MultipartFile file, String title) {
        try {
            // 文章正文图片使用“文章标题-时间戳-随机后缀”命名，便于在 COS 控制台和正文中辨认。
            return imageStorageService.store(file, "blog/article", title).publicPath();
        } catch (Exception e) {
            throw new RuntimeException("图片上传失败：" + e.getMessage(), e);
        }
    }

    /**
     * 批量迁移文章
     * @param dtos 文章列表
     * @param userId 用户id
     * @return int
     */
    @Override
    @Transactional
    public int migrateArticles(List<MigrateArticleDTO> dtos, Long userId) {
        int count = 0;
        for (MigrateArticleDTO dto : dtos) {
            BlogArticle article = new BlogArticle();
            article.setTitle(dto.getTitle());
            article.setContent(dto.getContent());
            // todo 后续引入AI来生成摘要信息
            //article.setSummary(dto.getSummary() != null ? dto.getSummary() :
            //        (dto.getContent() != null && dto.getContent().length() > 200
            //                ? dto.getContent().substring(0, 200) : dto.getContent()));
            article.setCategoryId(dto.getCategoryId() != null ? dto.getCategoryId() : null);
            article.setStatus("0");
            // TODO 封面功能暂未启用，恢复时统一接入文章/分类/全局封面兜底策略
            // article.setCover("");
            article.setCreateTime(new Date());
            article.setUserId(userId);
            article.setViewCount(0L);
            article.setLikeCount(0L);
            article.setCommentCount(0L);
            article.setTagIds(dto.getTagIds());

            blogArticleMapper.insertBlogArticle(article);
            saveArticleTags(article);
            count++;
        }
        return count;
    }

    /**
     * 封面功能暂未启用，空值保持为 null，避免 MyBatis 写入空字符串并覆盖已有封面。
     */
    private String normalizeCover(String cover) {
        String relativePath = blogUrlUtils.extractRelativePath(cover);
        return relativePath == null || relativePath.isBlank() ? null : relativePath;
    }

    private Long normalizeFolderId(Long folderId, Long userId) {
        if (folderId == null || folderId <= 0) {
            return null;
        }
        BlogArticleFolder folder = blogArticleFolderMapper.selectFolderById(folderId);
        if (folder == null || !userId.equals(folder.getUserId())) {
            throw new ServiceException("所属文件夹不存在或无权使用");
        }
        return folderId;
    }

    private void saveArticleTags(BlogArticle article) {
        if (article.getTagIds() == null || article.getTagIds().isEmpty()) {
            return;
        }
        List<Long> tagIds = article.getTagIds();

        articleTagRelationMapper.batchInsertArticleTagRelation(article.getId(), tagIds);

    }

    private void assertPublishedArticle(Long articleId) {
        requirePublishedArticle(articleId);
    }

    private BlogArticle requirePublishedArticle(Long articleId) {
        BlogArticle article = blogArticleMapper.selectArticleWithAuthor(articleId);
        if (article == null || !"0".equals(article.getStatus())) {
            throw new ServiceException("文章不存在或未发布");
        }
        return article;
    }

    private void attachSearchTagsAndUrls(List<BlogArticleSearchVO> results) {
        if (results == null || results.isEmpty()) {
            return;
        }
        List<Long> articleIds = results.stream().map(BlogArticleSearchVO::getId).toList();
        Map<Long, List<BlogTagVO>> tagMap = articleTagRelationMapper.selectTagsByArticleIds(articleIds)
                .stream()
                .collect(Collectors.groupingBy(BlogTagVO::getArticleId));
        for (BlogArticleSearchVO item : results) {
            item.setTags(tagMap.getOrDefault(item.getId(), List.of()));
            item.setCover(blogUrlUtils.resolveUrl(item.getCover()));
            item.setAuthorAvatar(blogUrlUtils.resolveUrl(item.getAuthorAvatar()));
        }
    }

    private String buildSearchExcerpt(String content, String summary, String keyword) {
        String contentText = toSearchPlainText(content);
        String summaryText = toSearchPlainText(summary);
        String source;
        int matchIndex;

        int contentMatchIndex = indexOfIgnoreCase(contentText, keyword);
        if (contentMatchIndex >= 0) {
            source = contentText;
            matchIndex = contentMatchIndex;
        } else if (!summaryText.isEmpty()) {
            source = summaryText;
            matchIndex = Math.max(0, indexOfIgnoreCase(summaryText, keyword));
        } else {
            source = contentText;
            matchIndex = 0;
        }

        if (source.isEmpty()) {
            return "";
        }
        if (source.length() <= SEARCH_EXCERPT_LENGTH) {
            return source;
        }

        int start = Math.max(0, matchIndex - SEARCH_EXCERPT_LEAD);
        int end = Math.min(source.length(), start + SEARCH_EXCERPT_LENGTH);
        if (end - start < SEARCH_EXCERPT_LENGTH && start > 0) {
            start = Math.max(0, end - SEARCH_EXCERPT_LENGTH);
        }
        String body = source.substring(start, end).trim();
        return (start > 0 ? "…" : "") + body + (end < source.length() ? "…" : "");
    }

    private String toSearchPlainText(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String text = value;
        text = text.replaceAll("(?m)^[ \\t]{0,3}#{1,6}[ \\t]+", "");
        text = text.replaceAll("(?m)^[ \\t]{0,3}>[ \\t]?", "");
        text = text.replaceAll("(?m)^[ \\t]{0,3}[-*+][ \\t]+", "");
        text = text.replaceAll("(?m)^[ \\t]{0,3}\\d+\\.[ \\t]+", "");
        text = text.replaceAll("(?m)^[ \\t]{0,3}:::[ \\t]*[A-Za-z]+[ \\t]*", "");
        text = text.replaceAll("(?m)^[ \\t]{0,3}:::[ \\t]*$", "");
        text = text.replaceAll("```(?:[A-Za-z0-9_+-]+)?", " ");
        text = text.replaceAll("!\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        text = text.replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1");

        String plain = Jsoup.parse(text).text();
        plain = plain.replace("\\times", "×")
                .replace("\\cdot", "·")
                .replace("\\div", "÷")
                .replace("\\left", "")
                .replace("\\right", "");
        plain = normalizeFractions(plain);
        plain = plain.replaceAll("\\\\[A-Za-z]+", " ");
        plain = plain.replace("$", "")
                .replace("{", "")
                .replace("}", "")
                .replaceAll(":::", " ")
                .replaceAll("`+", "")
                .replaceAll("(\\*\\*|__)(.*?)\\1", "$2");
        return plain.replaceAll("\\s+", " ").trim();
    }

    private String normalizeFractions(String text) {
        Matcher matcher = FRACTION_PATTERN.matcher(text);
        StringBuffer normalized = new StringBuffer();
        while (matcher.find()) {
            String numerator = formatMathAtom(matcher.group(1));
            String denominator = formatMathAtom(matcher.group(2));
            matcher.appendReplacement(normalized, Matcher.quoteReplacement(numerator + "/" + denominator));
        }
        matcher.appendTail(normalized);
        return normalized.toString();
    }

    private String formatMathAtom(String value) {
        String atom = value.replaceAll("\\\\[A-Za-z]+", "")
                .replace("$", "")
                .replace("{", "")
                .replace("}", "")
                .trim();
        if (atom.isEmpty()) {
            return atom;
        }
        return atom.matches("[\\p{L}\\p{N}.]+") ? atom : "(" + atom + ")";
    }

    private int indexOfIgnoreCase(String source, String keyword) {
        if (source == null || source.isEmpty() || keyword == null || keyword.isEmpty()) {
            return -1;
        }
        return source.toLowerCase(Locale.ROOT).indexOf(keyword.toLowerCase(Locale.ROOT));
    }

    private String escapeLike(String keyword) {
        return keyword.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private String excerpt(String value, int maxLength) {
        String text = value == null ? "" : value.trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }

    private void attachTagsAndUrls(List<BlogArticle> articles) {
        if (articles == null || articles.isEmpty()) {
            return;
        }
        List<Long> ids = articles.stream().map(BlogArticle::getId).toList();
        Map<Long, List<BlogTagVO>> tagMap = articleTagRelationMapper.selectTagsByArticleIds(ids)
                .stream()
                .collect(Collectors.groupingBy(BlogTagVO::getArticleId));
        for (BlogArticle article : articles) {
            List<BlogTagVO> tags = tagMap.getOrDefault(article.getId(), List.of());
            article.setTags(tags);
            article.setTagIds(tags.stream().map(BlogTagVO::getId).toList());
            blogUrlUtils.processUrls(article);
        }
    }
}
