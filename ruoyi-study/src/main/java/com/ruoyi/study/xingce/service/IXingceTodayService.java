package com.ruoyi.study.xingce.service;

import java.util.Map;

/**
 * 工作台「今日」页的补充数据 服务层
 *
 * 今日页的行动清单（待复习 / 待讲清）由 IXingceFeynmanService.selectQueue 提供，
 * 这里只补两块：③「接着上次」的续刷信息，④「进度与统计」的聚合数字。
 *
 * @author ruoyi
 * @date 2026-09-24
 */
public interface IXingceTodayService
{
    /**
     * 查询「接着上次」（行测侧）
     *
     * @param userId 当前登录用户
     * @return hasRecord 为 false 时表示还没做过题；否则带 moduleId / moduleName / lastTime / mode
     */
    public Map<String, Object> selectResume(Long userId);

    /**
     * 查询学习统计
     *
     * @param userId 当前登录用户
     * @return 今日/本周题量与正确率、连续学习天数、已掌握知识点数、各模块正确率
     */
    public Map<String, Object> selectStats(Long userId);
}
