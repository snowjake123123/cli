chcp 65001
echo off
set DIR=D:\exportScript
set fileName=saas部署.sql
**::跳转到脚本所在的目录**
del %fileName%
CD. > %fileName%
type %DIR%\saas_script\*.sql >> %fileName%
echo.>>%fileName%
type %DIR%\independent_deployment_script\*.sql >> %fileName%
echo.>>%fileName%
type %DIR%\other_script\*.sql >> %fileName%
echo.>>%fileName%
type %DIR%\procedure\*.sql >> %fileName%
echo "******************版本合并成功！**************************"
