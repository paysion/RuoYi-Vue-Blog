package com.ruoyi.ai_points_product.service.impl;

import java.util.Collections;
import java.util.List;

import com.ruoyi.ai_points_product.domain.AiPointsProduct;
import com.ruoyi.ai_points_product.mapper.AiPointsProductMapper;
import com.ruoyi.ai_user_account.service.IAiUserAccountService;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_points_product.mapper.AiUserPurchaseMapper;
import com.ruoyi.ai_points_product.domain.AiUserPurchase;
import com.ruoyi.ai_points_product.service.IAiUserPurchaseService;

@Service
@RequiredArgsConstructor
public class AiUserPurchaseServiceImpl implements IAiUserPurchaseService
{
    private final AiUserPurchaseMapper aiUserPurchaseMapper;
    private final AiPointsProductMapper productMapper;

    @Override
    public AiUserPurchase selectAiUserPurchaseByPurchaseId(Long purchaseId) {
        return aiUserPurchaseMapper.selectAiUserPurchaseByPurchaseId(purchaseId);
    }

    @Override
    public List<AiUserPurchase> selectAiUserPurchaseList(AiUserPurchase aiUserPurchase) {
        return aiUserPurchaseMapper.selectAiUserPurchaseList(aiUserPurchase);
    }

    @Override
    public int insertAiUserPurchase(AiUserPurchase aiUserPurchase) {
        aiUserPurchase.setCreateTime(DateUtils.getNowDate());
        return aiUserPurchaseMapper.insertAiUserPurchase(aiUserPurchase);
    }

    @Override
    public int updateAiUserPurchase(AiUserPurchase aiUserPurchase) {
        return aiUserPurchaseMapper.updateAiUserPurchase(aiUserPurchase);
    }

    @Override
    public int deleteAiUserPurchaseByPurchaseIds(Long[] purchaseIds) {
        return aiUserPurchaseMapper.deleteAiUserPurchaseByPurchaseIds(purchaseIds);
    }

    @Override
    public int deleteAiUserPurchaseByPurchaseId(Long purchaseId) {
        return aiUserPurchaseMapper.deleteAiUserPurchaseByPurchaseId(purchaseId);
    }

    @Override
    public List<AiUserPurchase> selectAiPointsProductListByUserId() {
        Long userId = SecurityUtils.getUserId();
        List<AiUserPurchase> list = aiUserPurchaseMapper.selectByUserId(userId);
        return list == null ? Collections.emptyList() : list;
    }

    @Override
    public boolean isPurchased(Long productId, Long userId) {
        return aiUserPurchaseMapper.countByUserIdAndProductId(userId, productId) > 0;
    }

    @Override
    public boolean insertAiUserPurchase(Long productId, Long userId) {
        AiUserPurchase aiUserPurchase = new AiUserPurchase();
        aiUserPurchase.setUserId(userId);
        aiUserPurchase.setProductId(productId);
        AiPointsProduct product = productMapper.selectAiPointsProductByProductId(productId);
        aiUserPurchase.setPointsCost(product.getPrice());
        aiUserPurchase.setCreateTime(DateUtils.getNowDate());
        return aiUserPurchaseMapper.insertAiUserPurchase(aiUserPurchase) > 0;
    }
}
