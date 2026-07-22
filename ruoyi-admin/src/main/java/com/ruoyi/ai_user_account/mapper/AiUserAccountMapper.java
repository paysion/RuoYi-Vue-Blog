package com.ruoyi.ai_user_account.mapper;

import java.util.List;

import com.ruoyi.ai_user_account.domain.AiUserAccount;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AiUserAccountMapper {
    AiUserAccount selectAiUserAccountByAccountId(Long accountId);
    List<AiUserAccount> selectAiUserAccountList(AiUserAccount aiUserAccount);
    int insertAiUserAccount(AiUserAccount aiUserAccount);
    int updateAiUserAccount(AiUserAccount aiUserAccount);
    int deleteAiUserAccountByAccountId(Long accountId);
    int deleteAiUserAccountByAccountIds(Long[] accountIds);

    @Select("SELECT * FROM ai_user_account WHERE user_id = #{userId}")
    AiUserAccount selectByUserId(@Param("userId") Long userId);

    @Update("UPDATE ai_user_account SET balance = balance - #{price}, total_spent = total_spent + #{price} WHERE user_id = #{userId} AND balance >= #{price}")
    int deductBalance(@Param("userId") Long userId, @Param("price") Long price);

    @Insert("INSERT INTO ai_user_account(user_id, balance, total_earned, version, create_time) VALUES(#{userId}, #{balance}, #{totalEarned}, #{version}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "accountId")
    int insert(AiUserAccount account);
}
