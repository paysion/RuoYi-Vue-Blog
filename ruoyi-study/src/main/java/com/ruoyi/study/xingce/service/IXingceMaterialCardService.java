package com.ruoyi.study.xingce.service;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceMaterialCard;

/**
 * 行测素材卡服务层
 *
 * @author ruoyi
 * @date 2026-12-08
 */
public interface IXingceMaterialCardService
{
    public XingceMaterialCard selectXingceMaterialCardById(Long id);

    public List<XingceMaterialCard> selectXingceMaterialCardList(XingceMaterialCard query);

    public int insertXingceMaterialCard(XingceMaterialCard card);

    public int updateXingceMaterialCard(XingceMaterialCard card);

    public XingceMaterialCard reviewXingceMaterialCard(Long id, Long userId);

    public int deleteXingceMaterialCardByIds(Long[] ids);
}
