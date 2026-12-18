package com.ruoyi.study.xingce.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.study.xingce.domain.XingceMaterialCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测素材卡 Mapper
 *
 * @author ruoyi
 * @date 2026-12-08
 */
@Mapper
public interface XingceMaterialCardMapper
{
    public XingceMaterialCard selectXingceMaterialCardById(Long id);

    public List<XingceMaterialCard> selectXingceMaterialCardList(XingceMaterialCard query);

    public int insertXingceMaterialCard(XingceMaterialCard card);

    public int updateXingceMaterialCard(XingceMaterialCard card);

    public int reviewXingceMaterialCard(@Param("id") Long id, @Param("userId") Long userId,
                                        @Param("reviewTime") Date reviewTime);

    public int deleteXingceMaterialCardByIds(@Param("ids") Long[] ids);
}
