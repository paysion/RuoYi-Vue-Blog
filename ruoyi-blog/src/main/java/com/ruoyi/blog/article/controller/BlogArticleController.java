package com.ruoyi.blog.article.controller;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog.article.domain.BlogArticle;
import com.ruoyi.blog.article.domain.dto.ArticleStatisticsDTO;
import com.ruoyi.blog.article.domain.dto.BlogArticleInteractionDTO;
import com.ruoyi.blog.article.domain.dto.BlogHomeFeedDTO;
import com.ruoyi.blog.article.domain.dto.MigrateArticleDTO;
import com.ruoyi.blog.article.domain.dto.MoveArticlesDTO;
import com.ruoyi.blog.article.domain.dto.UserProfileVO;
import com.ruoyi.blog.article.domain.vo.BlogArticleSearchVO;
import com.ruoyi.blog.article.service.IBlogArticleFolderService;
import com.ruoyi.blog.article.service.IBlogArticleService;
import com.ruoyi.blog.comment.service.IBlogFrontCommentService;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.blog.common.XssUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 博客文章 Controller — 统一前后台接口
 */
@Slf4j
@RestController
@RequestMapping("/blog/article")
@RequiredArgsConstructor
public class BlogArticleController extends BaseController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Set<String> ALLOWED_SEX_VALUES = Set.of("0", "1", "2");

    private final IBlogArticleService blogArticleService;
    private final IBlogArticleFolderService blogArticleFolderService;
    private final IBlogFrontCommentService blogFrontCommentService;
    private final ISysUserService sysUserService;
    private final XssUtils xssUtils;
    private final TokenService tokenService;


    /**
     * 分页查询文章列表
     * @param pageNum 当前页
     * @param pageSize 每页条数
     * @param categoryId 分类id（查询该分类及其子分类下的文章）
     * @return AjaxResult
     */
    @Anonymous
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "5") Integer pageSize,
                           @RequestParam(required = false) Long categoryId) {
        PageInfo<BlogArticle> page = blogArticleService.getArticlePage(pageNum, pageSize, categoryId, "0", null, null);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", page.getList());
        ajax.put("total", page.getTotal());
        return ajax;
    }

    /**
     * 公开文章搜索：只返回已发布文章的轻量结果，不暴露完整正文。
     */
    @Anonymous
    @GetMapping("/search")
    public AjaxResult search(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String categoryCode,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize) {
        String normalizedKeyword = trim(keyword);
        if (normalizedKeyword.isEmpty()) {
            return AjaxResult.error(400, "请输入搜索关键词");
        }
        if (normalizedKeyword.length() > 50) {
            return AjaxResult.error(400, "搜索关键词不能超过 50 个字符");
        }
        int safePageNum = Math.max(1, pageNum == null ? 1 : pageNum);
        int safePageSize = Math.max(1, Math.min(pageSize == null ? 10 : pageSize, 20));
        PageInfo<BlogArticleSearchVO> page = blogArticleService.searchPublishedArticles(
                normalizedKeyword, trim(categoryCode), safePageNum, safePageSize);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", page.getList());
        ajax.put("total", page.getTotal());
        ajax.put("pageNum", safePageNum);
        ajax.put("pageSize", safePageSize);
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

    /**
     * 首页内容流：最新文章、热门文章与最新评论。
     */
    @GetMapping("/home")
    @Anonymous
    public AjaxResult home(@RequestParam(defaultValue = "6") Integer latestLimit,
                           @RequestParam(defaultValue = "5") Integer popularLimit) {
        BlogHomeFeedDTO feed = blogArticleService.getHomeFeed(latestLimit, popularLimit);
        feed.setLatestComments(blogFrontCommentService.getLatestComments(6));
        return AjaxResult.success(feed);
    }

    /**
     * 后台编辑文章时读取单篇内容
     * 与 /detail/{id} 的公开阅读语义区分开：不加浏览量、不过滤草稿，并附带标签
     */
    @GetMapping("/edit/{id}")
    @PreAuthorize("@ss.hasPermi('blog_article:article:edit')")
    public AjaxResult getForEdit(@PathVariable Long id) {
        BlogArticle article = blogArticleService.getArticleForEdit(id);
        if (article == null) return AjaxResult.error("文章不存在");
        if (!canManageArticle(article)) return AjaxResult.error("无权编辑他人文章");
        return AjaxResult.success(article);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult getMyArticles(@RequestParam(defaultValue = "1") Integer pageNum,
                                    @RequestParam(defaultValue = "10") Integer pageSize,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) Long folderId,
                                    @RequestParam(defaultValue = "true") boolean includeChildren,
                                    @RequestParam(required = false) String keyword) {
        Long userId = SecurityUtils.getUserId();
        if (folderId != null && folderId > 0 && !blogArticleFolderService.folderBelongsToUser(folderId, userId)) {
            return AjaxResult.error("文件夹不存在或无权访问");
        }
        PageInfo<BlogArticle> page = blogArticleService.getUserArticles(
                userId, pageNum, pageSize, status, folderId, includeChildren, keyword);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", page.getList());
        ajax.put("total", page.getTotal());
        return ajax;
    }

    /**
     * 后台文章列表（可按状态筛选，供「文章管理 / 草稿箱」使用）
     * 与匿名可达的 /list 区分开：/list 固定只返回已发布；本接口要求登录，status 为空表示全部状态
     */
    @GetMapping("/manage/list")
    @PreAuthorize("@ss.hasPermi('blog_article:article:query')")
    public AjaxResult manageList(@RequestParam(defaultValue = "1") Integer pageNum,
                                 @RequestParam(defaultValue = "10") Integer pageSize,
                                 @RequestParam(required = false) Long categoryId,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(required = false) String title) {
        // 空串不能透传：mapper 用 <if test="status != null">，空串会拼成 status = '' 从而匹配 0 行
        String normalized = (status == null || status.isEmpty()) ? null : status;
        String normalizedTitle = (title == null || title.trim().isEmpty()) ? null : title.trim();
        Long ownerId = canManageAllArticles() ? null : SecurityUtils.getUserId();
        PageInfo<BlogArticle> page = blogArticleService.getArticlePage(
                pageNum, pageSize, categoryId, normalized, ownerId, normalizedTitle);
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
     * 当前用户收藏的文章。
     */
    @GetMapping("/favorites")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult favorites(@RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "6") Integer pageSize) {
        PageInfo<BlogArticle> page = blogArticleService.getFavoriteArticles(
                SecurityUtils.getUserId(), pageNum, pageSize);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 修改个人主页资料（昵称/性别/邮箱/手机号/个人简介）
     * @param vo 用户资料VO
     * @return AjaxResult
     */
    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    @Log(title = "个人主页资料", businessType = BusinessType.UPDATE)
    public AjaxResult updateProfile(@RequestBody UserProfileVO vo) {
        String nickName = trim(vo.getNickName());
        String sex = trim(vo.getSex());
        String email = trim(vo.getEmail());
        String phonenumber = trim(vo.getPhonenumber());
        String remark = trim(vo.getRemark());

        if (nickName.isEmpty()) {
            return error("昵称不能为空");
        }
        if (nickName.length() > 30) {
            return error("昵称长度不能超过30个字符");
        }
        if (sex.isEmpty()) {
            sex = "2";
        }
        if (!ALLOWED_SEX_VALUES.contains(sex)) {
            return error("性别参数不正确");
        }
        if (email.length() > 50) {
            return error("邮箱长度不能超过50个字符");
        }
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            return error("请输入正确的邮箱地址");
        }
        if (!phonenumber.isEmpty() && !MOBILE_PATTERN.matcher(phonenumber).matches()) {
            return error("请输入正确的手机号码");
        }
        if (remark.length() > 200) {
            return error("个人简介不能超过200个字符");
        }

        LoginUser loginUser = getLoginUser();
        SysUser user = new SysUser();
        user.setUserId(loginUser.getUserId());
        user.setNickName(nickName);
        user.setSex(sex);
        user.setEmail(email);
        user.setPhonenumber(phonenumber);
        user.setRemark(remark);

        if (!phonenumber.isEmpty() && !sysUserService.checkPhoneUnique(user)) {
            return error("手机号码已被其他账号使用");
        }
        if (!email.isEmpty() && !sysUserService.checkEmailUnique(user)) {
            return error("邮箱地址已被其他账号使用");
        }
        if (sysUserService.updateUserProfileInfo(user) <= 0) {
            return error("资料未发生变化或更新失败");
        }

        SysUser cachedUser = loginUser.getUser();
        cachedUser.setNickName(nickName);
        cachedUser.setSex(sex);
        cachedUser.setEmail(email);
        cachedUser.setPhonenumber(phonenumber);
        cachedUser.setRemark(remark);
        tokenService.setLoginUser(loginUser);
        return AjaxResult.success();
    }

    /**
     * 文章迁移
     * @param articles 文章列表
     * @return AjaxResult
     */
    @PostMapping("/migrate")
    @PreAuthorize("@ss.hasPermi('blog_article:article:add')")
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
    @PreAuthorize("@ss.hasPermi('blog_article:article:add')")
    public AjaxResult save(@Validated @RequestBody BlogArticle article) {
        xssUtils.escape(article);
        boolean result = blogArticleService.saveArticle(article, SecurityUtils.getUserId());
        // 一并返回新文章 id，便于编辑页保存后切换为「编辑该篇」而不会重复建文
        return result ? AjaxResult.success("保存成功").put("id", article.getId()) : AjaxResult.error("保存失败");
    }

    /**
     * 修改文章
     * @param article 文章
     * @return AjaxResult
     */
    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermi('blog_article:article:edit')")
    public AjaxResult update(@Validated @RequestBody BlogArticle article) {
        Long userId = SecurityUtils.getUserId();
        xssUtils.escape(article);
        BlogArticle exist = blogArticleService.selectBlogArticleById(article.getId());
        if (exist == null) return AjaxResult.error("文章不存在");
        if (!canManageArticle(exist)) return AjaxResult.error("无权修改他人文章");
        // 作者、浏览/点赞/评论数由系统维护，编辑请求不能改写
        article.setUserId(null);
        article.setViewCount(null);
        article.setLikeCount(null);
        article.setCommentCount(null);
        article.setCreateTime(null);
        boolean result = blogArticleService.updateArticle(article, exist.getUserId());
        return result ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    /**
     * 批量移动当前用户的文章到私有文件夹，folderId 为 0/null 时移到未归档。
     */
    @PutMapping("/move")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult move(@RequestBody MoveArticlesDTO request) {
        int count = blogArticleFolderService.moveArticles(
                request.getIds(), request.getFolderId(), SecurityUtils.getUserId());
        return count > 0
                ? AjaxResult.success("已移动 " + count + " 篇文章")
                : AjaxResult.error("文章未移动");
    }

    /**
     * 删除文章
     * @param ids 文章ID列表
     * @return AjaxResult
     */
    @DeleteMapping("/delete/{ids}")
    @PreAuthorize("@ss.hasPermi('blog_article:article:remove')")
    public AjaxResult delete(@PathVariable Long[] ids) {
        boolean result = blogArticleService.deleteArticles(
                ids, SecurityUtils.getUserId(), canManageAllArticles());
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
        return AjaxResult.success(blogArticleService.toggleLike(id, SecurityUtils.getUserId()));
    }

    /**
     * 切换文章收藏状态。
     */
    @PutMapping("/toggleFavorite/{id}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult favorite(@PathVariable Long id) {
        return AjaxResult.success(blogArticleService.toggleFavorite(id, SecurityUtils.getUserId()));
    }

    /**
     * 当前用户的点赞、收藏状态。
     */
    @GetMapping("/interaction/{id}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult interaction(@PathVariable Long id) {
        BlogArticleInteractionDTO interaction = blogArticleService.getInteraction(id, SecurityUtils.getUserId());
        return AjaxResult.success(interaction);
    }

    @PostMapping("/upload")
    @PreAuthorize("@ss.hasAnyPermi('blog_article:article:add,blog_article:article:edit')")
    public AjaxResult uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title) {
        try {
            String relativePath = blogArticleService.uploadImage(file, title);
            return AjaxResult.success("上传成功", relativePath);
        } catch (Exception e) {
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }

    // 导出是后台功能：原先标 @Anonymous，而查询条件可带 status，导致匿名能 ?status=1 导出全部草稿
    @PreAuthorize("@ss.hasPermi('blog_article:article:export')")
    @Log(title = "博客文章", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BlogArticle blogArticle) {
        if (!canManageAllArticles()) {
            blogArticle.setUserId(SecurityUtils.getUserId());
        }
        List<BlogArticle> list = blogArticleService.selectBlogArticleList(blogArticle);
        ExcelUtil<BlogArticle> util = new ExcelUtil<>(BlogArticle.class);
        util.exportExcel(response, list, "博客文章数据");
    }

    private boolean canManageArticle(BlogArticle article) {
        if (canManageAllArticles()) {
            return true;
        }
        Long userId = SecurityUtils.getUserId();
        return article.getUserId() != null && article.getUserId().equals(userId);
    }

    private boolean canManageAllArticles() {
        return SecurityUtils.hasPermi("blog_article:article:manage:all");
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
