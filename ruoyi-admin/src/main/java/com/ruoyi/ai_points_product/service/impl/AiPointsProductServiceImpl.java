package com.ruoyi.ai_points_product.service.impl;

import java.util.List;

import com.ruoyi.ai_points_product.service.IAiUserPurchaseService;
import com.ruoyi.ai_user_account.service.IAiUserAccountService;
import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_points_product.mapper.AiPointsProductMapper;
import com.ruoyi.ai_points_product.domain.AiPointsProduct;
import com.ruoyi.ai_points_product.service.IAiPointsProductService;

@Service
@RequiredArgsConstructor
public class AiPointsProductServiceImpl implements IAiPointsProductService
{
    private final AiPointsProductMapper aiPointsProductMapper;

    @Override
    public AiPointsProduct selectAiPointsProductByProductId(Long productId) {
        return aiPointsProductMapper.selectAiPointsProductByProductId(productId);
    }

    @Override
    public List<AiPointsProduct> selectAiPointsProductList(AiPointsProduct aiPointsProduct) {
        return aiPointsProductMapper.selectAiPointsProductList(aiPointsProduct);
    }

    @Override
    public int insertAiPointsProduct(AiPointsProduct aiPointsProduct) {
        aiPointsProduct.setCreateTime(DateUtils.getNowDate());
        return aiPointsProductMapper.insertAiPointsProduct(aiPointsProduct);
    }

    @Override
    public int updateAiPointsProduct(AiPointsProduct aiPointsProduct) {
        return aiPointsProductMapper.updateAiPointsProduct(aiPointsProduct);
    }

    @Override
    public int deleteAiPointsProductByProductIds(Long[] productIds) {
        return aiPointsProductMapper.deleteAiPointsProductByProductIds(productIds);
    }

    @Override
    public int deleteAiPointsProductByProductId(Long productId) {
        return aiPointsProductMapper.deleteAiPointsProductByProductId(productId);
    }

    @Override
    public Long getProductPrice(Long productId) {
        AiPointsProduct product = aiPointsProductMapper.selectAiPointsProductByProductId(productId);
        return product != null ? product.getPrice() : 0L;
    }
}
