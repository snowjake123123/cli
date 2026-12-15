package com.huake.erp.job.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSON;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.job.config.XxlJobConfig;
import com.huake.erp.job.vo.XxlJobReq;
import com.huake.erp.schedule.util.CronGeneratorUtil;
import com.xxl.job.core.biz.model.ReturnT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.net.HttpCookie;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * xxljob工具类
 *
 * @author lwk
 * @date 2024/10/09
 */

@Slf4j
@Component
public class XxlJobHttpService {


    /**
     * 该MAP主要用于缓存Xxl-Job的Cookie
     */
    private static Map<String, String> loginCookie = new HashMap<>();

    @Resource
    private XxlJobConfig properties;

    public Map<String, Object> buildFormData(XxlJobReq xxlJob) {
        Map<String, Object> formData = new HashMap<>();
        //xxl_job_group表对应的组
        formData.put("jobGroup", 2);
        //任务名称
        formData.put("jobDesc", xxlJob.getJobDesc());
        //用户姓名
        formData.put("author", xxlJob.getAuthor());
        formData.put("alarmEmail", "");
        formData.put("scheduleType", "CRON");
        //cron表达式
        formData.put("scheduleConf", CronGeneratorUtil.generateCronExpression(xxlJob.getTriggerTime()));
        formData.put("schedule_conf_CRON", "");
        formData.put("schedule_conf_FIX_RATE", "");
        formData.put("schedule_conf_FIX_DELAY", "");
        formData.put("glueType", "BEAN");
        //写死了，有多个处理可以用传参方式
        formData.put("executorHandler", "msgJobHandler");
        //传json文件的保存路径
        formData.put("executorParam", xxlJob.getExecutorParam());
        formData.put("executorRouteStrategy", "FIRST");
        formData.put("childJobId", "");
        formData.put("misfireStrategy", "DO_NOTHING");
        formData.put("executorBlockStrategy", "SERIAL_EXECUTION");
        formData.put("executorTimeout", "0");
        formData.put("executorFailRetryCount", "0");
        formData.put("glueRemark", "GLUE代码初始化");
        formData.put("glueSource", "");
        return formData;
    }

    /**
     * 添加定时任务
     *
     * @param xxlJob 定时任务请求对象
     * @return {@link Integer }
     */
    public Integer addJob(XxlJobReq xxlJob) {
        //这里的url接口路径一定要是自己F12抓取到的
        HttpRequest request = HttpRequest.post(properties.getAdminAddresses() + "/jobinfo/add")
                .header("Content-Type", "multipart/form-data")
                //每次请求都需要带上Cookie,getCookie方法在后面
                .header("Cookie", getCookie())
                .timeout(3000)
                .form(buildFormData(xxlJob));
        try (HttpResponse response = request.execute()) {
            // 执行 HTTP POST 请求创建定时任务
            String result = response.body();
            if (StrUtil.isNotBlank(result) && 200 == response.getStatus()) {
                //定时任务创建成功后拿到任务id
                ReturnT obj = JSON.parseObject(result, ReturnT.class);
                log.info("xxl-job定时任务创建成功，任务ID为：" + obj.toString());
                return (Integer) obj.getContent();
            } else {
                log.error("xxl-job定时任务创建失败");
            }
        } catch (Exception e) {
            log.info("xxl-job定时任务创建失败，发生异常：" + e.getMessage());
        }
        return null;
    }


    /**
     * 启动定时任务
     *
     * @param jobId 任务id
     */
    public void startJob(Integer jobId) {
        try {
            //创建后的定时任务默认是STOP状态,所以我们还要通过定时任务id调度任务启动接口
            HttpRequest requests = HttpRequest.post(properties.getAdminAddresses() + "/jobinfo/start")
                    .header("Content-Type", "multipart/form-data")
                    .header("Cookie", getCookie())
                    .timeout(3000)
                    .form("id", jobId);
            //通过HTTP请求启动定时任务
            HttpResponse responses = requests.execute();
            String results = responses.body();
            if (StrUtil.isNotBlank(results) && 200 == responses.getStatus()) {
                log.info("xxl-job定时任务{}启动成功。", jobId);
            } else {
                log.error("xxl-job定时任务{}启动失败。", jobId);
            }
        } catch (Exception e) {
            log.info("xxl-job定时任务启动失败，发生异常：" + e.getMessage());
        }
    }

    /**
     * 停止定时任务
     *
     * @param jobId 任务id
     */
    public void stopJob(Integer jobId) {
        try {
            //通过定时任务id调度任务停止接口
            HttpRequest requests = HttpRequest.post(properties.getAdminAddresses() + "/jobinfo/stop")
                    .header("Content-Type", "multipart/form-data")
                    .header("Cookie", getCookie())
                    .timeout(3000)
                    .form("id", jobId);
            //通过HTTP请求停止定时任务
            HttpResponse responses = requests.execute();
            String results = responses.body();
            if (StrUtil.isNotBlank(results) && 200 == responses.getStatus()) {
                log.info("xxl-job定时任务{}停止成功。", jobId);
            } else {
                log.error("xxl-job定时任务{}停止失败。", jobId);
            }
        } catch (Exception e) {
            log.info("xxl-job定时任务停止失败，发生异常：" + e.getMessage());
        }
    }

    /**
     * 2.查询定时任务:
     * 因为是动态实时创建定时任务,所以建议单独创建一个执行器去执行这些定时任务,方便后续批量进行查询出来进行删除。
     * 这里入参执行器ID,通过执行器ID来查询该执行器下所有Stop状态的定时任务,因为Xxl-job定时任务默认*在执行完最后一次任务后就会自动进入STOP状态,
     * 这样查询出来所有STOP状态任务后方便我们后续进行删除清理定时任务。
     *
     * @param jobGroup 任务组号
     * @return {@link List }<{@link Long }>
     */
    public List<Long> getJob(Integer jobGroup) {
        List<Long> idList = new LinkedList<>();
        try {
            HttpRequest request = HttpRequest.post(properties.getAdminAddresses() + "/jobinfo/pageList")
                    .header("Content-Type", "multipart/form-data")
                    .header("Cookie", getCookie())
                    .timeout(3000)
                    .form("jobGroup", jobGroup)
                    .form("triggerStatus", 0)
                    .form("start", 0);
            //执行 HTTP POST 请求启动定时任务
            HttpResponse response = request.execute();
            // 解析响应体
            ObjectMapper mapper = new ObjectMapper();
            JsonNode responseNode = mapper.readTree(response.body());
            JsonNode dataNode = responseNode.get("data");
            //遍历删除id对应的定时任务
            if (dataNode.isArray()) {
                for (JsonNode node : dataNode) {
                    Long id = node.get("id").asLong();
                    idList.add(id);
                }
            }
        } catch (IOException e) {
            log.error("解析响应体时发生异常：" + e.getMessage());
        } catch (Exception e) {
            log.error("查询定时任务时发生异常：" + e.getMessage());
        }
        return idList;
    }

    /**
     * 3.删除定时任务:
     * Xxl-job目前没有没有直接批量进行删除定时任务的,所以我们使用遍历去挨个删除,如果考虑到性能问题,
     * 单独创建一个定时来调用该删除方法即可,每天凌晨去执行该删除清理的定时任务。
     *
     * @param idList 定时任务id集合
     */
    public void removalJob(List<Long> idList) {
        try {
            for (Long id : idList) {
                HttpRequest requests = HttpRequest.post(properties.getAdminAddresses() + "/jobinfo/remove")
                        .header("Content-Type", "multipart/form-data")
                        .header("Cookie", getCookie())
                        .timeout(3000)
                        .form("id", id);
                //执行HTTP请求删除定时任务
                HttpResponse response = requests.execute();
                if (StrUtil.isNotBlank(response.body()) && 200 == response.getStatus()) {
                    log.info("定时任务{}删除成功。", id);
                } else {
                    log.error("定时任务{}删除失败。", id);
                }
            }
        } catch (Exception e) {
            log.error("删除定时任务时发生异常：" + e.getMessage());
        }
    }

    /**
     * 获取Cookie,重试三次
     *
     * @return {@link String }
     */
    public String getCookie() {
        for (int i = 0; i < 3; i++) {
            String cookieStr = loginCookie.get("XXL_JOB_LOGIN_IDENTITY");
            if (StrUtil.isNotEmpty(cookieStr)) {
                return "XXL_JOB_LOGIN_IDENTITY=" + cookieStr;
            }
            login();
        }
        throw new RuntimeException("获取 xxl-job cookie 失败!");
    }


    /**
     * 优先到MAP缓存中获取,如果没有获取到则会请求xxljob的登录来获取Cookie,这里提供三次失败可重试。
     */
    public void login() {
        try {
            String url = properties.getAdminAddresses() + "/login";
            HttpResponse response = HttpRequest.post(url)
//                    .form("userName", properties.getUserName())
//                    .form("password", properties.getPassword())
                    .timeout(3000)
                    .execute();
            List<HttpCookie> cookies = response.getCookies();
            Optional<HttpCookie> cookieOpt = cookies.stream()
                    .filter(cookie -> "XXL_JOB_LOGIN_IDENTITY".equals(cookie.getName())).findFirst();
            if (cookieOpt.isEmpty()) {
                throw new RuntimeException("获取 xxl-job cookie 失败!");
            }
            String value = cookieOpt.get().getValue();
            loginCookie.put("XXL_JOB_LOGIN_IDENTITY", value);
        } catch (Exception e) {
            log.error("xxl-job定时任务登录失败，发生异常{}", e.getMessage());
        }
    }
}
