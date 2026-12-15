package com.huake.erp.user.tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 海关总署「计量单位（CusUnit）」字典生成器 —— 预设入口。
 *
 * <p>真正的抓取 / 解密 / 生成逻辑全部在 {@link CustomsParamDictGenerator}，
 * 这里只是把计量单位的参数固化下来，避免每次敲一长串命令行，也避免复制一份加密代码。
 *
 * <pre>
 *   javac -encoding UTF-8 -d out CustomsParamDictGenerator.java CustomsUnitDictGenerator.java
 *   java -cp out com.huake.erp.user.tools.CustomsUnitDictGenerator [输出SQL路径]
 * </pre>
 *
 * <p>要抓别的参数（币制 CusCurr、港口 CusPort、成交方式 CusTransac ……）直接用
 * {@link CustomsParamDictGenerator}，先 {@code --list} 看编码。
 *
 * @author generated for huake-erp
 */
public class CustomsUnitDictGenerator {

    static final String[] PRESET = {
            "--param=CusUnit",
            "--dict-type=customs_unit",
            "--dict-name=海关计量单位",
            "--type-id=60",
            "--data-id-base=1881000005000",
    };

    public static void main(String[] args) throws Exception {
        List<String> argv = new ArrayList<>(Arrays.asList(PRESET));
        if (args.length > 0) {
            // 允许用位置参数覆盖输出路径，保持旧用法兼容
            java.nio.file.Path out = java.nio.file.Paths.get(args[0]);
            argv.add("--out=" + args[0]);
            java.nio.file.Path dir = out.toAbsolutePath().getParent();
            if (dir != null) {
                // 原始数据跟着 SQL 放同一个目录，便于核对
                argv.add("--raw=" + dir.resolve("customs_unit_raw.json"));
            }
        }
        CustomsParamDictGenerator.main(argv.toArray(new String[0]));
    }
}
