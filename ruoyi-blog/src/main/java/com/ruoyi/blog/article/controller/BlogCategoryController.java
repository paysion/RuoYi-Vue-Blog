package com.ruoyi.blog.article.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.blog.article.domain.BlogCategory;
import com.ruoyi.blog.article.service.IBlogCategoryService;
import com.ruoyi.common.utils.poi.ExcelUtil;

/**
 * 博客分类Controller
 *
 * @author ruoyi
 * @date 2026-07-27
 */
@RestController
@RequestMapping("/blog_article/category")
public class BlogCategoryController extends BaseController
{
    @Autowired
    private IBlogCategoryService blogCategoryService;

    /**
     * 查询博客分类列表
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:list')")
    @GetMapping("/list")
    public AjaxResult list(BlogCategory blogCategory)
    {
        if (blogCategory.getParams() == null || blogCategory.getParams().isEmpty()) {
            // 无查询条件时返回树形结构
            List<BlogCategory> tree = blogCategoryService.buildCategoryTree();
            return success(tree);
        }
        // 有条件查询时返回平铺列表
        List<BlogCategory> list = blogCategoryService.selectBlogCategoryList(blogCategory);
        return success(list);
    }

    /**
     * 导出博客分类列表
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:export')")
    @Log(title = "博客分类", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BlogCategory blogCategory)
    {
        List<BlogCategory> list = blogCategoryService.selectBlogCategoryList(blogCategory);
        ExcelUtil<BlogCategory> util = new ExcelUtil<BlogCategory>(BlogCategory.class);
        util.exportExcel(response, list, "博客分类数据");
    }

    /**
     * 获取博客分类详细信息
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(blogCategoryService.selectBlogCategoryById(id));
    }

    /**
     * 获取分类下拉树列表
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:list')")
    @GetMapping("/treeSelect")
    public AjaxResult treeSelect()
    {
        List<BlogCategory> tree = blogCategoryService.buildCategoryTreeSelect();
        return success(tree);
    }

    /**
     * 根据code获取分类子树
     * 博客前台模块学习页（/blog/gongkao/:type）未登录也会调用，需匿名放行
     */
    @Anonymous
    @GetMapping("/treeByCode/{code}")
    public AjaxResult treeByCode(@PathVariable String code)
    {
        BlogCategory tree = blogCategoryService.getCategoryTreeByCode(code);
        return tree == null ? error("分类不存在") : success(tree);
    }

    /**
     * 新增博客分类
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:add')")
    @Log(title = "博客分类", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BlogCategory blogCategory)
    {
        return toAjax(blogCategoryService.insertBlogCategory(blogCategory));
    }

    /**
     * 修改博客分类
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:edit')")
    @Log(title = "博客分类", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BlogCategory blogCategory)
    {
        return toAjax(blogCategoryService.updateBlogCategory(blogCategory));
    }

    /**
     * 删除博客分类
     */
    @PreAuthorize("@ss.hasPermi('blog_article:category:remove')")
    @Log(title = "博客分类", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(blogCategoryService.deleteBlogCategoryByIds(ids));
    }
}
