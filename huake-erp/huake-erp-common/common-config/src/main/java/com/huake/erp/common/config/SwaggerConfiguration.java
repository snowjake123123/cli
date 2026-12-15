package com.huake.erp.common.config;

import com.github.xiaoymin.knife4j.spring.annotations.EnableKnife4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.context.request.async.DeferredResult;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.builders.RequestParameterBuilder;
import springfox.documentation.oas.annotations.EnableOpenApi;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Contact;
import springfox.documentation.service.RequestParameter;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


/**
 * swagger配置
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@Configuration
@EnableOpenApi
@EnableKnife4j
@Profile({"local", "dev", "test", "my", "myy"})
public class SwaggerConfiguration {

    @Bean
    public Docket system() {
        return new Docket(DocumentationType.OAS_30)
                .globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("系统管理")
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.system.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket report() {
        return new Docket(DocumentationType.OAS_30)
                .globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("数据管家")
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.report.controller"))
                .paths(PathSelectors.any())
                .build();
    }


    @Bean
    public Docket user() {
        return new Docket(DocumentationType.OAS_30)
                .globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("用户管理")
                .select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.user.controller"))
                .paths(PathSelectors.any()).build();
    }


    @Bean
    public Docket wecom() {
        return new Docket(DocumentationType.OAS_30)
                .globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("企微对接")
                .select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.wecom.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket suser() {
        return new Docket(DocumentationType.OAS_30)
                .globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("登录管理")
                .select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.security.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket exhibition() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("展会营销").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.edm.marketing.exhibition.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket message() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("消息推送服务").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.message.controller"))
                .paths(PathSelectors.any()).build().genericModelSubstitutes(DeferredResult.class);
    }

    private List<RequestParameter> getRequest() {
        List<RequestParameter> list = new ArrayList<>();
        RequestParameterBuilder tokenBuilder = new RequestParameterBuilder();
        tokenBuilder.name("Authorization").description("token").in("header")
                .required(true).accepts(Collections.singleton(MediaType.APPLICATION_JSON)).build();
        list.add(tokenBuilder.build());
        return list;
    }

    @Bean
    public Docket crm() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("客户管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.crm.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket file() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("文件管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.file.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket mail() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("邮件服务").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.mail.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket bp() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("业务伙伴").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.bp.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket business() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("业务中心").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.business.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket adminManage() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("行政").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.asset.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket follower() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("跟单管理").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.follower.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket wms() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("仓储中心").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.wms.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket migrations() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("迁移中心").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.wms.migration.controller"))
                .paths(PathSelectors.any()).build();
    }
    @Bean
    public Docket pm() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true)
                .groupName("生产管理").select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.pm.controller"))
                .paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket fms() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("财务管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.fms.controller")).paths(PathSelectors.any()).build();
    }


    @Bean
    public Docket product() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest()).apiInfo(apiInfo())
                .enable(true).groupName("产品管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.product.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket workflow() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("流程中心").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.workflow.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket workbenches() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("工作台").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.workbenches.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket collaborativeOffice() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("协同办公").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.co.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket formManagement() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("表单管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.form.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket humanResource() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("人力资源")
                .select().apis(RequestHandlerSelectors.basePackage("com.huake.erp.hr.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket edmResource() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("营销管理").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.edm.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket commonResource() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("公共业务").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.common.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket schedule() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("周期组件").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.schedule.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket rule() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("编码规则").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.rule.controller")).paths(PathSelectors.any()).build();
    }

    @Bean
    public Docket chat() {
        return new Docket(DocumentationType.OAS_30).globalRequestParameters(getRequest())
                .apiInfo(apiInfo()).enable(true).groupName("聊天服务").select()
                .apis(RequestHandlerSelectors.basePackage("com.huake.erp.chat.controller")).paths(PathSelectors.any()).build();
    }


    private ApiInfo apiInfo() {
        return new ApiInfoBuilder().title("久火ERP").description("")
                .contact(new Contact("400-026-2606", "https://www.jiufire.com", "info@jiufire.com")).version("1.0").build();
    }

}
