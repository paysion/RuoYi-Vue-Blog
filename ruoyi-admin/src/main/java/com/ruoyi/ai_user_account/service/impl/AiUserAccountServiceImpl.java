package com.ruoyi.ai_user_account.service.impl;

import java.util.List;

import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_user_account.mapper.AiUserAccountMapper;
import com.ruoyi.ai_user_account.domain.AiUserAccount;
import com.ruoyi.ai_user_account.service.IAiUserAccountService;

@Service
@RequiredArgsConstructor
public class AiUserAccountServiceImpl implements IAiUserAccountService
{
    private final AiUserAccountMapper aiUserAccountMapper;
    private static final Long DEFAULT_BALANCE = 10L;

    @Override
    public AiUserAccount selectAiUserAccountByAccountId(Long accountId) {
        return aiUserAccountMapper.selectAiUserAccountByAccountId(accountId);
    }

    @Override
    public List<AiUserAccount> selectAiUserAccountList(AiUserAccount aiUserAccount) {
        return aiUserAccountMapper.selectAiUserAccountList(aiUserAccount);
    }

    @Override
    public int insertAiUserAccount(AiUserAccount aiUserAccount) {
        aiUserAccount.setCreateTime(DateUtils.getNowDate());
        return aiUserAccountMapper.insertAiUserAccount(aiUserAccount);
    }

    @Override
    public int updateAiUserAccount(AiUserAccount aiUserAccount) {
        aiUserAccount.setUpdateTime(DateUtils.getNowDate());
        return aiUserAccountMapper.updateAiUserAccount(aiUserAccount);
    }

    @Override
    public int deleteAiUserAccountByAccountIds(Long[] accountIds) {
        return aiUserAccountMapper.deleteAiUserAccountByAccountIds(accountIds);
    }

    @Override
    public int deleteAiUserAccountByAccountId(Long accountId) {
        return aiUserAccountMapper.deleteAiUserAccountByAccountId(accountId);
    }

    @Override
    public Long selectAiUserAccountBalanceByUserId(Long userId) {
        AiUserAccount account = aiUserAccountMapper.selectByUserId(userId);
        if (account != null) {
            return account.getBalance();
        }
        account = new AiUserAccount();
        account.setUserId(userId);
        account.setBalance(DEFAULT_BALANCE);
        account.setTotalEarned(DEFAULT_BALANCE);
        account.setVersion(1L);
        account.setCreateTime(DateUtils.getNowDate());
        aiUserAccountMapper.insert(account);
        return DEFAULT_BALANCE;
    }

    @Override
    public boolean deductUserPoints(Long price, Long userId) {
        return aiUserAccountMapper.deductBalance(userId, price) > 0;
    }
}
