package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.enums.attendance.HrAttImportSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportParseResultDto;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.List;

/**
 * 考勤导入来源解析分发服务。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Service
public class HrAttImportParseService {

    @Resource
    private HrAttDingTalkImportParseService hrAttDingTalkImportParseService;
    @Resource
    private HrAttTemplateImportParseService hrAttTemplateImportParseService;

    /**
     * 按来源和考勤类型解析文件。
     *
     * @param file 导入文件
     * @param source 导入来源
     * @param type 考勤类型
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parse(MultipartFile file, HrAttImportSourceEnum source,
                                                  HrAttImportTypeEnum type) {
        return switch (source) {
            case DING_TALK -> hrAttDingTalkImportParseService.parse(file, type);
            case TEMPLATE -> hrAttTemplateImportParseService.parse(file, type);
        };
    }
}
