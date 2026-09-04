package com.ruoyi.blog_people_daily.provider;

import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.blog_people_daily.service.ISourceSubscriptionService;

/**
 * 多源时评抓取编排器：遍历所有 {@link Provider}，统一入库去重。
 *
 * <p>每源独立异常隔离——单个来源失败不影响其他来源正常抓取，并汇总新增条数。
 * 新增来源只需新增一个 Provider 实现，此处无需改动。
 *
 * <p>运行前先把代码 Provider 集合同步进订阅表（缺省启用），再按订阅表启停状态过滤，
 * 已被管理端「停用」的来源本轮跳过——从而支持运行期订阅/退订，无需动代码。
 *
 * @author ruoyi
 */
@Service
public class SourceManager
{
    private static final Logger log = LoggerFactory.getLogger(SourceManager.class);

    private final List<Provider> providers;
    private final IBlogPeopleDailyService peopleDailyService;
    private final ISourceSubscriptionService subscribeService;

    public SourceManager(List<Provider> providers, IBlogPeopleDailyService peopleDailyService,
            ISourceSubscriptionService subscribeService)
    {
        this.providers = providers;
        this.peopleDailyService = peopleDailyService;
        this.subscribeService = subscribeService;
    }

    /**
     * 抓取全部启用来源并入库
     *
     * @return 全来源新增条数合计
     */
    public int runAll()
    {
        // 1) 订阅表收敛到代码 Provider 集合并获取启用来源键（同步后新 Provider 已默认启用）
        subscribeService.syncProvidersFromCode(providers);
        Set<String> enabledKeys = subscribeService.selectEnabledSourceKeys();

        int total = 0;
        for (Provider provider : providers)
        {
            // 2) 跳过已被管理端停用的来源
            if (!enabledKeys.contains(provider.sourceKey()))
            {
                log.info("[多源抓取] 来源 {} 已停用，跳过", provider.sourceName());
                continue;
            }
            try
            {
                List<NormalizedEntry> entries = provider.resolve();
                int inserted = 0;
                for (NormalizedEntry entry : entries)
                {
                    inserted += peopleDailyService.insertIfAbsent(entry.toEntity());
                }
                total += inserted;
                if (inserted > 0)
                {
                    log.info("[多源抓取] {} 新增 {} 条（batch {}）", provider.sourceName(), inserted, entries.size());
                }
            }
            catch (Exception ex)
            {
                // 单源失败不阻断其他源
                log.error("[多源抓取] 来源 {} 抓取失败: {}", provider.sourceName(), ex.getMessage(), ex);
            }
        }
        log.info("[多源抓取] 全部来源完成，合计新增 {} 条", total);
        return total;
    }
}