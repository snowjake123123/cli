FROM jiufire-acr-registry.cn-hangzhou.cr.aliyuncs.com/jiufire/basic/jdk:17.0.16

# 设置工作目录
WORKDIR /app

# 将构建的jar文件复制到容器中
# 注意：请将target/your-app-name.jar替换为你的实际jar包路径
COPY jh-mail-biz/target/jh-mail-biz.jar app.jar

# 暴露应用内部端口（Spring Boot应用实际监听的端口）
EXPOSE 8081
# 暴露执行器端口
EXPOSE 9998

# 设置时区环境变量
ENV TZ=Asia/Shanghai

# 设置字符编码为UTF-8
ENV LANG=C.UTF-8
ENV LC_ALL=C.UTF-8

ENV USER_TIMEZONE="-Duser.timezone=Asia/Shanghai"

# 设置JVM启动参数（可选）
ENV JAVA_OPTS="\
-XX:MaxMetaspaceSize=512m \
-XX:+UseG1GC \
-XX:+UseContainerSupport \
-XX:InitialRAMPercentage=50.0 \
-XX:MaxRAMPercentage=75.0 \
-XX:+HeapDumpOnOutOfMemoryError \
-XX:HeapDumpPath=/tmp"

# 启动Spring Boot应用
# 添加 -Dfile.encoding=UTF-8 解决中文乱码问题
ENTRYPOINT ["sh", "-c", "java -Dfile.encoding=UTF-8 $JAVA_OPTS $USER_TIMEZONE -jar /app/app.jar"]
