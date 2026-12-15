package com.huake.erp.file.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.ResultMap;
import org.apache.ibatis.mapping.ResultMapping;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 释放文件时按 private_read 决定能不能删私有路径下的对象：文件列表的嵌套映射必须取到这一列，否则私有录音释放后对象删不掉。
 */
class SysFileRelatedMapperXmlTest {

    @Test
    void nestedFilesMapPrivateRead() throws Exception {
        MybatisConfiguration configuration = new MybatisConfiguration();
        Path xml = Path.of("src/main/java/com/huake/erp/file/dao/mapper/SysFileRelatedMapper.xml");
        try (InputStream in = Files.newInputStream(xml)) {
            new XMLMapperBuilder(in, configuration, xml.toString(), configuration.getSqlFragments()).parse();
        }
        ResultMap vo = configuration.getResultMap(SysFileRelatedMapper.class.getName() + ".BaseResultVOMap");
        String nested = vo.getResultMappings().stream().filter(m -> "files".equals(m.getProperty()))
                .map(ResultMapping::getNestedResultMapId).findFirst().orElseThrow();
        assertTrue(configuration.getResultMap(nested).getMappedProperties().contains("privateRead"));
    }
}
