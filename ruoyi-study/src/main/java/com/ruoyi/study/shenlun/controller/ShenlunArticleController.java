package com.ruoyi.study.shenlun.controller;

import java.util.List;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.shenlun.domain.ShenlunArticle;
import com.ruoyi.study.shenlun.service.IShenlunArticleService;

/**
 * 申论文章 前台接口（工作台私密，需登录）
 *
 * 三类内容共用本表：fanwen 范文 / practice 练习稿 / review 复盘笔记。
 * 「写作与复盘」页写稿存 practice、复盘存 review，靠 paper_id + question_no 关联到具体某套卷的某道题。
 *
 * 用户隔离：工作台是私人空间，所有读写都按当前登录用户过滤。
 * user_id 为 NULL 的是早期无归属数据，无法确认归属时禁止默认放行，需管理员核实后迁移。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/shenlun/article")
public class ShenlunArticleController extends BaseController
{
    @Autowired
    private IShenlunArticleService shenlunArticleService;

    /**
     * 申论文章列表（分页，可按类型/状态/标题/标签/试卷/题号过滤）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           ShenlunArticle query)
    {
        query.setUserId(SecurityUtils.getUserId());
        PageHelper.startPage(pageNum, pageSize);
        List<ShenlunArticle> list = shenlunArticleService.selectShenlunArticleList(query);
        PageInfo<ShenlunArticle> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 申论文章详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(assertOwned(id));
    }

    /**
     * 新增申论文章
     *
     * 返回创建后的实体（含自增 id）而不是 toAjax 的 code/msg ——
     * 「写作与复盘」存草稿后要把 id 记下来，否则第二次保存会再建一篇重复的稿。
     * 请求体里的 userId 会被服务端覆写为当前登录用户，传了也不生效。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody ShenlunArticle shenlunArticle)
    {
        shenlunArticle.setUserId(SecurityUtils.getUserId());
        shenlunArticleService.insertShenlunArticle(shenlunArticle);
        return success(shenlunArticle);
    }

    /**
     * 修改申论文章
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody ShenlunArticle shenlunArticle)
    {
        if (shenlunArticle.getId() == null)
        {
            throw new ServiceException("缺少文章ID");
        }
        assertOwned(shenlunArticle.getId());
        return toAjax(shenlunArticleService.updateShenlunArticle(shenlunArticle));
    }

    /**
     * 删除申论文章
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        for (Long id : ids)
        {
            assertOwned(id);
        }
        return toAjax(shenlunArticleService.deleteShenlunArticleByIds(ids));
    }

    /**
     * 校验文章存在且属于当前用户
     *
     * @param id 文章ID
     * @return 文章
     */
    private ShenlunArticle assertOwned(Long id)
    {
        ShenlunArticle article = shenlunArticleService.selectShenlunArticleById(id);
        if (article == null)
        {
            throw new ServiceException("文章不存在或已被删除");
        }
        Long userId = SecurityUtils.getUserId();
        if (!Objects.equals(article.getUserId(), userId))
        {
            throw new ServiceException("无权操作他人的文章");
        }
        return article;
    }
}
