package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingcePaper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测真题卷Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingcePaperMapper
{
    /**
     * 查询行测真题卷
     *
     * @param id 卷主键
     * @return 行测真题卷
     */
    public XingcePaper selectXingcePaperById(Long id);

    /**
     * 根据源站卷ID查询行测真题卷（去重）
     *
     * @param source 源站卷ID
     * @return 行测真题卷
     */
    public XingcePaper selectXingcePaperBySource(String source);

    /**
     * 查询行测真题卷列表
     *
     * @param xingcePaper 行测真题卷
     * @return 行测真题卷集合
     */
    public List<XingcePaper> selectXingcePaperList(XingcePaper xingcePaper);

    /**
     * 新增行测真题卷
     *
     * @param xingcePaper 行测真题卷
     * @return 结果
     */
    public int insertXingcePaper(XingcePaper xingcePaper);

    /**
     * 修改行测真题卷
     *
     * @param xingcePaper 行测真题卷
     * @return 结果
     */
    public int updateXingcePaper(XingcePaper xingcePaper);

    /**
     * 删除行测真题卷
     *
     * @param id 卷主键
     * @return 结果
     */
    public int deleteXingcePaperById(Long id);

    /**
     * 批量删除行测真题卷
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXingcePaperByIds(@Param("ids") Long[] ids);
}