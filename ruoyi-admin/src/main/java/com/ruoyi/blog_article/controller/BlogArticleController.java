package com.ruoyi.blog_article.controller;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_article.domain.BlogArticle;
import com.ruoyi.blog_article.domain.dto.ArticleStatisticsDTO;
import com.ruoyi.blog_article.domain.dto.MigrateArticleDTO;
import com.ruoyi.blog_article.domain.dto.UserProfileVO;
import com.ruoyi.blog_article.service.IBlogArticleService;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.utils.BlogUrlUtils;
import com.ruoyi.utils.XssUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/**
 * 博客文章 Controller — 统一前后台接口
 */
@Slf4j
@RestController
@RequestMapping("/blog/article")
@RequiredArgsConstructor
public class BlogArticleController extends BaseController {

    @Value("${ruoyi.domain}")
    private String domain;
    private final IBlogArticleService blogArticleService;
    private final ISysUserService sysUserService;
    private final BlogUrlUtils blogUrlUtils;
    private final XssUtils xssUtils;


    /**
     * 分页查询文章列表
     * @param pageNum 当前页
     * @param pageSize 每页条数
     * @param categoryId 分类id
     * @return AjaxResult
     */
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "5") Integer pageSize,
                           @RequestParam(required = false) Long categoryId) {
        PageInfo<BlogArticle> page = blogArticleService.getArticlePage(pageNum, pageSize, categoryId, "0");
        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", page.getList());
        ajax.put("total", page.getTotal());
        return ajax;
    }

    @GetMapping("/detail/{id}")
    @Anonymous
    public AjaxResult getDetail(@PathVariable Long id) {
        blogArticleService.incrementViewCount(id);
        BlogArticle article = blogArticleService.getArticleWithAuthor(id);
        if (article == null) return AjaxResult.error("文章不存在或已删除");
        return AjaxResult.success(article);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult getMyArticles(@RequestParam(defaultValue = "1") Integer pageNum,
                                    @RequestParam(defaultValue = "10") Integer pageSize,
                                    @RequestParam(required = false) String status) {
        Long userId = SecurityUtils.getUserId();
        PageInfo<BlogArticle> page = blogArticleService.getUserArticles(userId, pageNum, pageSize, status);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", page.getList());
        ajax.put("total", page.getTotal());
        return ajax;
    }

    /**
     * 统计文章数量，评论和标签
     * @return AjaxResult
     */
    @GetMapping("/statistics")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult getStatistics() {
        ArticleStatisticsDTO statistics = blogArticleService.getStatistics(SecurityUtils.getUserId());
        return AjaxResult.success(statistics);
    }

    /**
     * 个人主页聚合数据：当前用户资料 + 统计 + 文章分类/标签聚合
     * @return AjaxResult
     */
    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult getProfile() {
        return AjaxResult.success(blogArticleService.getUserProfile(SecurityUtils.getUserId()));
    }

    /**
     * 修改个人主页资料（昵称/性别/邮箱/手机号/个人简介）
     * @param vo 用户资料VO
     * @return AjaxResult
     */
    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult updateProfile(@RequestBody UserProfileVO vo) {
        SysUser user = new SysUser();
        user.setUserId(SecurityUtils.getUserId());
        user.setNickName(vo.getNickName());
        user.setSex(vo.getSex());
        user.setEmail(vo.getEmail());
        user.setPhonenumber(vo.getPhonenumber());
        user.setRemark(vo.getRemark());
        sysUserService.updateUserProfileInfo(user);
        return AjaxResult.success();
    }

    /**
     * 文章迁移
     * @param articles 文章列表
     * @return AjaxResult
     */
    @PostMapping("/migrate")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult migrate(@RequestBody List<MigrateArticleDTO> articles) {
        Long userId = SecurityUtils.getUserId();
        int count = blogArticleService.migrateArticles(articles, userId);
        return AjaxResult.success("成功迁移 " + count + " 篇文章");
    }

    /**
     * 新增文章
     * @param article 文章
     * @return AjaxResult
     */
    @PostMapping("/save")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult save(@Validated @RequestBody BlogArticle article) {
        xssUtils.escape(article);
        boolean result = blogArticleService.saveArticle(article, SecurityUtils.getUserId());
        return result ? AjaxResult.success("保存成功") : AjaxResult.error("保存失败");
    }

    /**
     * 修改文章
     * @param article 文章
     * @return AjaxResult
     */
    @PutMapping("/update")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult update(@Validated @RequestBody BlogArticle article) {
        Long userId = SecurityUtils.getUserId();
        xssUtils.escape(article);
        BlogArticle exist = blogArticleService.selectBlogArticleById(article.getId());
        if (exist == null) return AjaxResult.error("文章不存在");
        if (!exist.getUserId().equals(userId)) return AjaxResult.error("无权修改他人文章");
        article.setCover(blogUrlUtils.extractRelativePath(article.getCover()));
        boolean result = blogArticleService.updateArticle(article);
        return result ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    /**
     * 删除文章
     * @param ids 文章ID列表
     * @return AjaxResult
     */
    @DeleteMapping("/delete/{ids}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult delete(@PathVariable Long[] ids) {
        boolean result = blogArticleService.deleteArticles(ids, SecurityUtils.getUserId());
        return result ? AjaxResult.success("删除成功") : AjaxResult.error("删除失败");
    }

    /**
     * 切换文章点赞状态
     * @param id 文章ID
     * @return AjaxResult
     */
    @PutMapping("/toggleLike/{id}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult like(@PathVariable Long id) {
        boolean result = blogArticleService.toggleLike(id);
        return result ? AjaxResult.success("操作成功") : AjaxResult.error("操作失败");
    }

    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            String relativePath = blogArticleService.uploadImage(file);
            return AjaxResult.success("上传成功", domain + relativePath);
        } catch (Exception e) {
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }

    @Anonymous
    @Log(title = "博客文章", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BlogArticle blogArticle) {
        List<BlogArticle> list = blogArticleService.selectBlogArticleList(blogArticle);
        ExcelUtil<BlogArticle> util = new ExcelUtil<>(BlogArticle.class);
        util.exportExcel(response, list, "博客文章数据");
    }
}
