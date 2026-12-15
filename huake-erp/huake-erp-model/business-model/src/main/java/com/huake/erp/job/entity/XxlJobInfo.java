package com.huake.erp.job.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * xxl-job info
 *
 * @author xuxueli  2016-1-12 18:25:49
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "xxl_job_info")
@ApiModel(value = "xxl-job任务信息")
public class XxlJobInfo {

    // 主键ID
    @TableId(type = IdType.AUTO)
    private Integer id;
    // 执行器主键ID
    private Integer jobGroup;
    private String jobDesc;
    private Date addTime;
    private Date updateTime;
    // 负责人
    private String author;
    // 报警邮件
    private String alarmEmail;
    // 调度类型
    private String scheduleType;
    // 调度配置，值含义取决于调度类型
    private String scheduleConf;
    // 调度过期策略
    private String misfireStrategy;
    // 执行器路由策略
    private String executorRouteStrategy;
    // 执行器，任务Handler名称
    private String executorHandler;
    // 执行器，任务参数
    private String executorParam;
    // 阻塞处理策略
    private String executorBlockStrategy;
    // 任务执行超时时间，单位秒
    private Integer executorTimeout = 0;
    // 失败重试次数
    private Integer executorFailRetryCount = 0;
    // GLUE类型	#com.xxl.job.core.glue.GlueTypeEnum
    private String glueType;
    // GLUE源代码
    private String glueSource;
    // GLUE备注
    private String glueRemark;
    // GLUE更新时间
    private Date glueUpdatetime;
    // 子任务ID，多个逗号分隔
    private String childJobId;
    // 调度状态：0-停止，1-运行
    private Integer triggerStatus;
    // 上次调度时间
    private Long triggerLastTime = System.currentTimeMillis();
    // 下次调度时间
    private Long triggerNextTime;
}
