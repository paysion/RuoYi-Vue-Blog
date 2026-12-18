package com.ruoyi.study.shenlun.mapper;

import java.util.List;
import com.ruoyi.study.shenlun.domain.ShenlunPaper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 申论真题卷Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@Mapper
public interface ShenlunPaperMapper
{
    /**
     * 查询申论真题卷列表（不含整卷 HTML 大字段）
     *
     * @param shenlunPaper 查询条件（province/year）
     * @return 申论真题卷集合
     */
    public List<ShenlunPaper> selectShenlunPaperList(ShenlunPaper shenlunPaper);

    /**
     * 查询申论真题卷详情（含整卷 HTML）
     *
     * @param id 试卷主键
     * @return 申论真题卷
     */
    public ShenlunPaper selectShenlunPaperById(Long id);

    /**
     * 根据源站卷ID查询申论真题卷（爬虫幂等去重）
     *
     * @param source 源站卷ID
     * @return 申论真题卷
     */
    public ShenlunPaper selectShenlunPaperBySource(String source);

    /**
     * 新增申论真题卷（爬虫落库）
     *
     * @param shenlunPaper 申论真题卷
     * @return 结果
     */
    public int insertShenlunPaper(ShenlunPaper shenlunPaper);

    /**
     * 更新整卷清洗切分结果（材料/作答要求回填）
     *
     * @param shenlunPaper 仅需 id、materialHtml、questionHtml
     * @return 结果
     */
    public int updateSplitContent(ShenlunPaper shenlunPaper);
}
