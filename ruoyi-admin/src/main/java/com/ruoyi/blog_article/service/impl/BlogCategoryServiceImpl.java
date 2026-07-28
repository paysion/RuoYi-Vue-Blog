package com.ruoyi.blog_article.service.impl;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_article.mapper.BlogCategoryMapper;
import com.ruoyi.blog_article.domain.BlogCategory;
import com.ruoyi.blog_article.service.IBlogCategoryService;

/**
 * 博客分类Service业务层处理
 *
 * @author ruoyi
 * @date 2026-07-27
 */
@Service
public class BlogCategoryServiceImpl implements IBlogCategoryService
{
    @Autowired
    private BlogCategoryMapper blogCategoryMapper;

    @Override
    public BlogCategory selectBlogCategoryById(Long id)
    {
        return blogCategoryMapper.selectBlogCategoryById(id);
    }

    @Override
    public List<BlogCategory> selectBlogCategoryList(BlogCategory blogCategory)
    {
        return blogCategoryMapper.selectBlogCategoryList(blogCategory);
    }

    @Override
    public int insertBlogCategory(BlogCategory blogCategory)
    {
        blogCategory.setCreateTime(DateUtils.getNowDate());
        setAncestors(blogCategory);
        return blogCategoryMapper.insertBlogCategory(blogCategory);
    }

    @Override
    public int updateBlogCategory(BlogCategory blogCategory)
    {
        blogCategory.setUpdateTime(DateUtils.getNowDate());
        setAncestors(blogCategory);
        return blogCategoryMapper.updateBlogCategory(blogCategory);
    }

    @Override
    public int deleteBlogCategoryByIds(Long[] ids)
    {
        return blogCategoryMapper.deleteBlogCategoryByIds(ids);
    }

    @Override
    public int deleteBlogCategoryById(Long id)
    {
        return blogCategoryMapper.deleteBlogCategoryById(id);
    }

    @Override
    public List<BlogCategory> buildCategoryTree()
    {
        List<BlogCategory> all = blogCategoryMapper.selectBlogCategoryList(new BlogCategory());
        return buildTree(all, 0L);
    }

    /**
     * 构建分类树
     * @return
     */
    @Override
    public List<BlogCategory> buildCategoryTreeSelect()
    {
        List<BlogCategory> all = blogCategoryMapper.selectBlogCategoryList(new BlogCategory());
        List<BlogCategory> treeList = buildTree(all, 0L);
        // 在树下拉中加入顶级节点
        BlogCategory top = new BlogCategory();
        top.setId(0L);
        top.setName("根节点");
        top.setChildren(treeList);
        List<BlogCategory> result = new ArrayList<>();
        result.add(top);
        return result;
    }

    /**
     * 通过code查询分类树
     * @param code 分类标识
     * @return
     */
    @Override
    public BlogCategory getCategoryTreeByCode(String code) {
        BlogCategory root = blogCategoryMapper.selectBlogCategoryByCode(code);
        if (root == null) return null;

        List<BlogCategory> all = blogCategoryMapper.selectBlogCategoryList(new BlogCategory());
        List<BlogCategory> children = buildTree(all, root.getId());
        root.setChildren(children.isEmpty() ? null : children);
        return root;
    }

    // ==================== 私有方法 ====================

    private List<BlogCategory> buildTree(List<BlogCategory> all, Long parentId) {
        return all.stream()
                .filter(c -> parentId.equals(c.getParentId()))
                .peek(c -> {
                    List<BlogCategory> children = buildTree(all, c.getId());
                    c.setChildren(children.isEmpty() ? null : children);
                })
                .collect(Collectors.toList());
    }

    private void setAncestors(BlogCategory category) {
        Long parentId = category.getParentId();
        if (parentId == null || parentId == 0L) {
            category.setAncestors("0");
        } else {
            BlogCategory parent = blogCategoryMapper.selectBlogCategoryById(parentId);
            if (parent != null) {
                category.setAncestors(parent.getAncestors() + "," + parentId);
            }
        }
    }
}
