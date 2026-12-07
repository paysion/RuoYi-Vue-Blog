package com.ruoyi.blog_article.controller;

import com.ruoyi.blog_article.domain.BlogArticleFolder;
import com.ruoyi.blog_article.service.IBlogArticleFolderService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台作者私有文章文件夹。
 */
@RestController
@RequestMapping("/blog/article/folder")
@RequiredArgsConstructor
public class BlogArticleFolderController extends BaseController
{
    private final IBlogArticleFolderService articleFolderService;

    @GetMapping("/tree")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult tree()
    {
        return AjaxResult.success(articleFolderService.getFolderTree(SecurityUtils.getUserId()));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public AjaxResult create(@RequestBody BlogArticleFolder folder)
    {
        return AjaxResult.success("文件夹已创建", articleFolderService.createFolder(folder, SecurityUtils.getUserId()));
    }

    @PutMapping
    @PreAuthorize("isAuthenticated()")
    public AjaxResult update(@RequestBody BlogArticleFolder folder)
    {
        boolean result = articleFolderService.updateFolder(folder, SecurityUtils.getUserId());
        return result ? AjaxResult.success("文件夹已更新") : AjaxResult.error("文件夹更新失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult delete(@PathVariable Long id)
    {
        boolean result = articleFolderService.deleteFolder(id, SecurityUtils.getUserId());
        return result ? AjaxResult.success("文件夹已删除，文章已移到未归档") : AjaxResult.error("文件夹删除失败");
    }
}
