FROM jiufire-acr-registry.cn-hangzhou.cr.aliyuncs.com/jiufire/basic/jdk:17

# 设置工作目录
WORKDIR /app

# 将构建的jar文件复制到容器中
# 注意：请将target/your-app-name.jar替换为你的实际jar包路径
COPY huake-erp-starter/target/huake-erp-starter.jar app.jar
COPY Aspose.License.xml ./
COPY fonts/simsun.ttc .

COPY fonts/ /usr/share/fonts/
RUN fc-cache -fv

# AI 云记的音视频处理（导入视频抽音轨、网页录音压缩、APP 分段录音合并、测时长）要用 ffmpeg / ffprobe。
# 用 musl 全静态编译的 ffmpeg 7.1.1（mwader/static-ffmpeg:7.1.1，已转存到公司 ACR，按摘要锁定）。
# 不再用 johnvansickle 的静态版：它静态链接 glibc，在本镜像的 K8s 容器里解析域名会段错误，读 OSS 地址的处理全部失败。
COPY --from=jiufire-acr-registry.cn-hangzhou.cr.aliyuncs.com/jiufire/basic/ffmpeg@sha256:6769881cc02c80d33e387750a8e144d162adfab2775e934dd97899261dda3a0c /ffmpeg /ffprobe /usr/local/bin/
RUN ffmpeg -version > /dev/null && ffprobe -version > /dev/null

# 暴露应用内部端口（Spring Boot应用实际监听的端口）
EXPOSE 8020
# 暴露执行器端口
EXPOSE 9993

# 设置时区环境变量
ENV TZ=Asia/Shanghai

ENV USER_TIMEZONE="-Duser.timezone=Asia/Shanghai"

# 设置JVM启动参数（可选）
# 安全加固：全局禁用 AutoType（@type），覆盖 fastjson 1.x / fastjson2 反序列化 RCE（CVE-2026-16723 / QVD-2026-45876）
ENV JAVA_OPTS="\
-Dfastjson2.parser.safeMode=true \
-Dfastjson.parser.safeMode=true \
-XX:MaxMetaspaceSize=2048m \
-XX:MetaspaceSize=256m \
-XX:+UseG1GC \
-XX:MaxGCPauseMillis=200 \
-XX:+UseContainerSupport \
-XX:InitialRAMPercentage=50.0 \
-XX:MaxRAMPercentage=75.0 \
-XX:+HeapDumpOnOutOfMemoryError \
-XX:HeapDumpPath=/tmp \
-Xlog:gc*:file=/tmp/gc.log:time,uptime,level,tags:filecount=5,filesize=50m"

# 启动Spring Boot应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS $USER_TIMEZONE -jar /app/app.jar"]
