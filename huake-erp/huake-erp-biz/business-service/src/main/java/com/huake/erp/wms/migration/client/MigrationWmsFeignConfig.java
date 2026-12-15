package com.huake.erp.wms.migration.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostRepairFactsRespDto;
import feign.Request;
import feign.codec.Decoder;
import feign.codec.Encoder;
import feign.form.spring.SpringFormEncoder;
import feign.optionals.OptionalDecoder;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.cloud.openfeign.support.FeignEncoderProperties;
import org.springframework.cloud.openfeign.support.HttpMessageConverterCustomizer;
import org.springframework.cloud.openfeign.support.ResponseEntityDecoder;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.cloud.openfeign.support.SpringEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.io.InputStream;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * 历史迁移 Feign 客户端超时配置。
 *
 * <p>来源分片发送使用数据库租约控制并发与恢复（发送租约 15 分钟），
 * HTTP 读超时必须显著小于租约时长，确保挂死连接及时释放、过期租约可被回收后重发。</p>
 *
 * @author kimi0614
 * @since 2026-09-03
 */
public class MigrationWmsFeignConfig {

    /**
     * 连接超时秒数
     */
    private static final long CONNECT_TIMEOUT_SECONDS = 10L;

    /**
     * 读超时秒数；必须小于来源分片发送租约时长，为租约回收留出空间
     */
    private static final long READ_TIMEOUT_SECONDS = 300L;

    /**
     * 算法成本命令按原摘要使用的数值类型发送，避免面向页面的Long字符串化改变已固化意图。
     * 仅作用于当前迁移客户端；其他命令继续使用原Spring消息转换器及编码配置。
     *
     * @param messageConverters 原HTTP消息转换器
     * @param encoderProperties 原Feign编码配置
     * @param customizers 原HTTP消息转换器定制器
     * @return 保留算法成本原命令内容的编码器
     */
    @Bean
    public Encoder migrationWmsEncoder(ObjectFactory<HttpMessageConverters> messageConverters,
                                       FeignEncoderProperties encoderProperties,
                                       ObjectProvider<HttpMessageConverterCustomizer> customizers) {
        Encoder delegate = new SpringEncoder(new SpringFormEncoder(), messageConverters, encoderProperties, customizers);
        return (value, bodyType, template) -> {
            if (value instanceof AlgorithmCostRepairReqDto) {
                // 原请求摘要和操作号不得重算；Map中的数字及原有字符串分别保持原类型。
                template.header("Content-Type", "application/json; charset=UTF-8");
                template.body(JSON.toJSONBytes(value, JSONWriter.Feature.MapSortField,
                        JSONWriter.Feature.WriteBigDecimalAsPlain), StandardCharsets.UTF_8);
                return;
            }
            delegate.encode(value, bodyType, template);
        };
    }

    /**
     * 成本事实中的未定型小数按原十进制读取，避免Double中转使真实金额与原意图比较失败。
     *
     * @param messageConverters 原HTTP消息转换器
     * @param customizers       原HTTP消息转换器定制器
     * @return 仅对成本事实响应精确解码的迁移客户端解码器
     */
    @Bean
    public Decoder migrationWmsDecoder(ObjectFactory<HttpMessageConverters> messageConverters,
                                       ObjectProvider<HttpMessageConverterCustomizer> customizers) {
        Decoder delegate = new OptionalDecoder(new ResponseEntityDecoder(new SpringDecoder(messageConverters, customizers)));
        return (response, type) -> {
            if (type instanceof ParameterizedType result && result.getRawType() == BaseResult.class
                    && result.getActualTypeArguments()[0] == MigrationCostRepairFactsRespDto.class) {
                if (response.body() == null) {
                    return null;
                }
                // 保留远端原有字符串ID，不改变金额或原摘要；其他响应继续使用原Spring解码链。
                try (InputStream body = response.body().asInputStream()) {
                    return JSON.parseObject(body, type);
                }
            }
            return delegate.decode(response, type);
        };
    }

    /**
     * 迁移客户端专用超时，覆盖全局默认值。
     *
     * @return Feign 请求超时选项
     */
    @Bean
    @Primary
    public Request.Options migrationWmsRequestOptions() {
        return new Request.Options(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS,
                READ_TIMEOUT_SECONDS, TimeUnit.SECONDS, true);
    }
}
