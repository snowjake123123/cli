package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.entity.EdmEmail;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.edm.entity.EdmEmailCampaignVo;
import com.huake.erp.edm.service.EdmEmailCampaignService;
import com.huake.erp.edm.service.EdmMailService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.entity.EdmEmailCampaign;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 邮件营销活动表(EdmEmailCampaign)表控制层
 *
 * @author makejava
 * @since 2024-07-03
 */
@RestController
@Api(tags = "邮件营销活动表管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "edmEmailCampaign")
public class EdmEmailCampaignController {
    /**
     * 服务对象
     */
    @Resource
    private EdmEmailCampaignService edmEmailCampaignService;
    @Resource
    private EdmMailService edmMailService;

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询邮件营销活动表详情")
    @SysLog(value = "查询邮件营销活动表详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmEmailCampaignVo> getEdmEmailCampaignById(@PathVariable Long id) {
        return edmEmailCampaignService.getEdmEmailCampaignById(id);
    }

    @PostMapping(value = "liststatus")
    @ApiOperation(value = "列表状态")
    public BaseResult<List<EdmEmailCampaignVo>> listStatus(@RequestBody EdmEmailCampaignSearchVo searchVo) {
        return edmEmailCampaignService.getEdmEmailCampaignById(searchVo.getIds());
    }

    /**
     * 新增数据
     *
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增邮件营销活动表")
    @SysLog(value = "新增邮件营销活动表", logType = LogEnumType.INSERT)
    public BaseResult<EdmEmailCampaign> insert(@Valid @RequestBody EdmEmailCampaignVo edmEmailCampaign) {
        return edmEmailCampaignService.insert(edmEmailCampaign);
    }

    @PostMapping("start")
    @ApiOperation(value = "启动活动")
    @SysLog(value = "启动活动", logType = LogEnumType.INSERT)
    public BaseResult<EdmEmailCampaignVo> start(@Valid @RequestBody EdmEmailCampaignVo edmEmailCampaign) {
        return edmEmailCampaignService.start(edmEmailCampaign, true);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页列表")
    public BaseResult<Page<EdmEmailCampaign>> getPage(@RequestBody EdmEmailCampaignSearchVo searchVo) {
        return BaseResult.ofSuccess(edmEmailCampaignService.getPage(searchVo));
    }

    /**
     * 编辑数据
     *
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改邮件营销活动表")
    @SysLog(value = "修改邮件营销活动表", logType = LogEnumType.UPDATE)
    public BaseResult<EdmEmailCampaign> update(@Validated({UpdateGroup.class}) @RequestBody EdmEmailCampaignVo edmEmailCampaign) {
        return edmEmailCampaignService.update(edmEmailCampaign);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除邮件营销活动表")
    @SysLog(value = "删除邮件营销活动表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return edmEmailCampaignService.delete(idList);
    }

    /**
     * 简单测试
     *
     * @param mail
     * @return
     */
    @PostMapping("send")
    public BaseResult send(EdmEmail mail) {
        try {
            edmMailService.send(mail);
        } catch (ServiceException e) {
           throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ServiceException(e);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 队列测试
     *
     * @param mail
     * @return
     */
    @PostMapping("queue")
    public BaseResult queue(EdmEmail mail) {
        try {
            edmMailService.sendQueue(mail);
            edmMailService.sendRedisQueue(mail);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ServiceException(e);
        }
        return BaseResult.ofSuccess();
    }

    @PostMapping("/upload")
    public ResponseEntity<List<String>> uploadExcel(@RequestParam("file") MultipartFile file) {
        List<String> emails = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0); // 假设第一个sheet包含数据
            int rowNum = 1; // 从第二行开始解析

            while (rowNum <= sheet.getLastRowNum()) {
                Row row = sheet.getRow(rowNum);
                if (row == null) {
                    break;
                }

                // 读取指定列的数据
                String email = getCellValue(row.getCell(0));
                String customerName = getCellValue(row.getCell(1));
                String contactName = getCellValue(row.getCell(2));
                String country = getCellValue(row.getCell(3));
                String phone = getCellValue(row.getCell(4));
                String companyWebsite = getCellValue(row.getCell(5));
                String note = getCellValue(row.getCell(6));

                // 假设这些列的数据已经符合要求，可以存入数据库
                // 实际应用中，可能需要进一步验证和处理这些数据
                // ...

                // 添加到数组中
                emails.add(email);

                rowNum++;
            }
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }

        return ResponseEntity.ok(emails);
    }

    private String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                return String.valueOf(cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return String.valueOf(cell.getCellFormula());
            case BLANK:
                return "";
            case ERROR:
                return "";
            default:
                return "";
        }
    }
}

