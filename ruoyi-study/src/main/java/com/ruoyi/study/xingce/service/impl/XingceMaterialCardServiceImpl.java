package com.ruoyi.study.xingce.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.domain.XingceMaterialCard;
import com.ruoyi.study.xingce.mapper.XingceMaterialCardMapper;
import com.ruoyi.study.xingce.service.IXingceMaterialCardService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;

/**
 * 行测素材卡 Service
 *
 * @author ruoyi
 * @date 2026-12-08
 */
@Service
public class XingceMaterialCardServiceImpl implements IXingceMaterialCardService
{
    @Autowired
    private XingceMaterialCardMapper xingceMaterialCardMapper;

    @Override
    public XingceMaterialCard selectXingceMaterialCardById(Long id)
    {
        return xingceMaterialCardMapper.selectXingceMaterialCardById(id);
    }

    @Override
    public List<XingceMaterialCard> selectXingceMaterialCardList(XingceMaterialCard query)
    {
        return xingceMaterialCardMapper.selectXingceMaterialCardList(query);
    }

    @Override
    public int insertXingceMaterialCard(XingceMaterialCard card)
    {
        Date now = DateUtils.getNowDate();
        if (card.getCardType() == null || card.getCardType().trim().isEmpty())
        {
            card.setCardType("text");
        }
        if (card.getReviewCount() == null)
        {
            card.setReviewCount(0);
        }
        card.setCreateTime(now);
        card.setUpdateTime(now);
        return xingceMaterialCardMapper.insertXingceMaterialCard(card);
    }

    @Override
    public int updateXingceMaterialCard(XingceMaterialCard card)
    {
        card.setUpdateTime(DateUtils.getNowDate());
        return xingceMaterialCardMapper.updateXingceMaterialCard(card);
    }

    @Override
    public XingceMaterialCard reviewXingceMaterialCard(Long id, Long userId)
    {
        int rows = xingceMaterialCardMapper.reviewXingceMaterialCard(id, userId, DateUtils.getNowDate());
        if (rows == 0)
        {
            throw new ServiceException("素材卡不存在或无权访问");
        }
        return xingceMaterialCardMapper.selectXingceMaterialCardById(id);
    }

    @Override
    public int deleteXingceMaterialCardByIds(Long[] ids)
    {
        return xingceMaterialCardMapper.deleteXingceMaterialCardByIds(ids);
    }
}
