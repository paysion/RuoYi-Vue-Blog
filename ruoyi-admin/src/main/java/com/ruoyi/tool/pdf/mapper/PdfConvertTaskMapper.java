package com.ruoyi.tool.pdf.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.tool.pdf.domain.PdfConvertTask;

/**
 * PDF 转换任务 Mapper。
 */
public interface PdfConvertTaskMapper
{
    int insertTask(PdfConvertTask task);

    PdfConvertTask selectTaskById(Long id);

    PdfConvertTask selectTaskBySourceToken(String sourceToken);

    List<PdfConvertTask> selectTaskList(PdfConvertTask query);

    List<Long> selectActiveTaskIds(@Param("statuses") List<String> statuses,
            @Param("limit") int limit);

    List<Long> selectCleanupTaskIds(@Param("before") Date before,
            @Param("limit") int limit);

    int markSubmitting(@Param("id") Long id);

    int markSubmitted(@Param("id") Long id,
            @Param("wpsTaskId") String wpsTaskId,
            @Param("submittedTime") Date submittedTime);

    int updateProgress(@Param("id") Long id,
            @Param("status") String status,
            @Param("progress") Integer progress,
            @Param("wpsStatus") Integer wpsStatus,
            @Param("errorMsg") String errorMsg);

    int markSuccess(@Param("id") Long id,
            @Param("status") String status,
            @Param("progress") Integer progress,
            @Param("wpsStatus") Integer wpsStatus,
            @Param("resultPath") String resultPath,
            @Param("resultName") String resultName,
            @Param("resultSize") Long resultSize);

    int markTerminal(@Param("id") Long id,
            @Param("status") String status,
            @Param("wpsStatus") Integer wpsStatus,
            @Param("errorMsg") String errorMsg);

    int deleteTaskById(Long id);
}
