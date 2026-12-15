package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 考勤导入文件 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttImportFileMapper extends BaseMapper<HrAttImportFile> {
    /**
     * 一次保存本批最多10份来源文件身份。
     *
     * @param list 文件集合
     * @return 新增行数
     */
    int insertFiles(@Param("list") List<HrAttImportFile> list);

    /**
     * 一次回写本批文件解析状态，避免逐文件写库。
     *
     * @param files 已解析文件
     * @return 更新行数
     */
    int updateParsedFiles(@Param("files") List<HrAttImportFile> files);
}
