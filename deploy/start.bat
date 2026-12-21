@echo off
chcp 65001 >nul
setlocal EnableExtensions

rem 所有路径相对脚本所在目录（%~dp0）解析，规范化为无 .. 的绝对路径供 Docker 挂载
set "DEPLOY_DIR=%~dp0"
if "%DEPLOY_DIR:~-1%"=="\" set "DEPLOY_DIR=%DEPLOY_DIR:~0,-1%"
for %%I in ("%DEPLOY_DIR%\..") do set "ROOT_DIR=%%~fI"
set "ENV_FILE=%DEPLOY_DIR%\.env"
set "SERVER_DIR=%ROOT_DIR%\server"
set "DIST_DIR=%SERVER_DIR%\server\build\install\server"
set "TARGET_DIR=%DEPLOY_DIR%\data\gameserver"
set "GRADLE_CACHE_VOLUME=simplejavaactor-gradle-cache"

set "SKIP_BUILD=0"
set "SKIP_TEST=0"
set "NO_PAUSE=0"

:parse_args
if "%~1"=="" goto :args_done
if /I "%~1"=="--skip-build" set "SKIP_BUILD=1"
if /I "%~1"=="--no-build" set "SKIP_BUILD=1"
if /I "%~1"=="--skip-test" set "SKIP_TEST=1"
if /I "%~1"=="--no-pause" set "NO_PAUSE=1"
shift
goto :parse_args
:args_done

rem 严格从 deploy\.env 加载全部环境变量，严禁在脚本中使用默认值，缺失即报错退出
if not exist "%ENV_FILE%" (
    echo [ERROR] 未找到环境变量文件: "%ENV_FILE%"
    echo [ERROR] 请先复制 deploy\.env.example 为 deploy\.env 并完成配置！
    goto :failed
)

set "REQUIRED_ENV_VARS=NACOS_IMAGE MONGODB_IMAGE REDIS_IMAGE JAVA_BUILDER_IMAGE GAME_SERVER_IMAGE CONTAINER_TIMEZONE MONGODB_CONTAINER_USER RPC_CONFIG_PUBLIC_IP RPC_CONFIG_PORT_OFFSET HOST_PORT_NACOS HOST_PORT_NACOS_HTTP HOST_PORT_NACOS_GRPC HOST_PORT_REDIS HOST_PORT_MONGODB HOST_PORT_PORTAL HOST_PORT_PORTAL_RPC HOST_PORT_INSIGHT HOST_PORT_INSIGHT_RPC HOST_PORT_CENTER_RPC HOST_PORT_MAP1_RPC HOST_PORT_GAME1 HOST_PORT_GAME1_RPC HOST_PORT_GAME2 HOST_PORT_GAME2_RPC HOST_PORT_GAME3 HOST_PORT_GAME3_RPC HOST_PORT_GAME4 HOST_PORT_GAME4_RPC HOST_PORT_GAME5 HOST_PORT_GAME5_RPC HOST_PORT_GAME6 HOST_PORT_GAME6_RPC HOST_PORT_GAME7 HOST_PORT_GAME7_RPC HOST_PORT_GAME8 HOST_PORT_GAME8_RPC HOST_PORT_GAME9 HOST_PORT_GAME9_RPC HOST_PORT_GAME10 HOST_PORT_GAME10_RPC"
for %%K in (%REQUIRED_ENV_VARS%) do set "%%K="

for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%ENV_FILE%") do (
    if not "%%~A"=="" set "%%~A=%%~B"
)

set "ENV_MISSING=0"
for %%K in (%REQUIRED_ENV_VARS%) do (
    if not defined %%K (
        echo [ERROR] deploy\.env 缺少必填环境变量: %%K
        set "ENV_MISSING=1"
    )
)
if "%ENV_MISSING%"=="1" (
    echo [ERROR] 请参照 deploy\.env.example 补全 deploy\.env 后重试！
    goto :failed
)

where docker >nul 2>&1
if errorlevel 1 (
    echo [ERROR] 未检测到 docker 命令，请先安装并启动 Docker Desktop！
    goto :failed
)
docker info >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker 引擎未运行，请先启动 Docker Desktop 后重试！
    goto :failed
)

echo ============================================================
echo   SimpleJavaActor 传奇 MMO 10 服集群构建与有序起服
echo   起服顺序: infra -^> center -^> map1/game1~game10 -^> portal/insight
echo ============================================================
echo.

set "GRADLE_TASKS=test :server:installDist"
if "%SKIP_TEST%"=="1" set "GRADLE_TASKS=:server:installDist"

if "%SKIP_BUILD%"=="1" (
    echo [1/4] 已指定 --skip-build，跳过 Docker JDK 25 编译打包...
) else (
    echo [1/4] 正在 Docker JDK 25 容器内执行 Gradle（%GRADLE_TASKS%，本地无需安装 JDK）...
    docker run --rm ^
        -e GRADLE_USER_HOME=/gradle-cache ^
        -v "%ROOT_DIR%:/workspace" ^
        -v "%GRADLE_CACHE_VOLUME%:/gradle-cache" ^
        -w /workspace/server ^
        "%JAVA_BUILDER_IMAGE%" sh -c "set -e; sh ./gradlew --no-daemon --console=plain %GRADLE_TASKS%"
    if errorlevel 1 (
        echo [ERROR] Docker 容器内 Gradle 编译或测试失败
        goto :failed
    )
)

echo [2/4] 正在按依赖逆序优雅关闭现有 Docker Compose 集群...
call "%DEPLOY_DIR%\stop.bat" --no-pause
if errorlevel 1 (
    echo [WARN] 优雅停服返回非零状态，将继续同步产物并启动...
)

if "%SKIP_BUILD%"=="1" (
    echo [3/4] 已指定 --skip-build，跳过同步服务端产物...
) else (
    echo [3/4] 正在同步服务端产物至 deploy\data\gameserver...
    if not exist "%TARGET_DIR%" mkdir "%TARGET_DIR%"
    if exist "%TARGET_DIR%\bin" rmdir /s /q "%TARGET_DIR%\bin"
    if exist "%TARGET_DIR%\lib" rmdir /s /q "%TARGET_DIR%\lib"
    xcopy /E /I /Y "%DIST_DIR%\*" "%TARGET_DIR%\" >nul
    if errorlevel 1 (
        echo [ERROR] 同步产物失败
        goto :failed
    )

    if exist "%ROOT_DIR%\server\common\src\main\resources\config\json" (
        if not exist "%TARGET_DIR%\config\json" mkdir "%TARGET_DIR%\config\json"
        xcopy /E /I /Y "%ROOT_DIR%\server\common\src\main\resources\config\json\*" "%TARGET_DIR%\config\json\" >nul
    )
)

echo [4/4] 正在按服务依赖分层启动 Docker Compose 全集群（16 容器）...
pushd "%DEPLOY_DIR%"

echo   -^> [Stage 1/4] 启动基础设施（mongodb / redis / nacos）...
docker compose up -d --force-recreate --no-deps --remove-orphans mongodb redis nacos
if errorlevel 1 (
    echo [ERROR] 基础设施启动失败
    popd
    goto :failed
)

echo      等待 mongodb / redis / nacos 就绪...
call :wait_infra
if errorlevel 1 (
    echo [ERROR] 基础设施未在超时时间内就绪
    popd
    goto :failed
)

echo   -^> [Stage 2/4] 启动中心服（center）...
docker compose up -d --force-recreate --no-deps center
if errorlevel 1 (
    echo [ERROR] center 启动失败
    popd
    goto :failed
)

echo      等待 center（gRPC:%HOST_PORT_CENTER_RPC%）就绪...
call :wait_tcp_ports "center:%HOST_PORT_CENTER_RPC%" 60
if errorlevel 1 (
    echo [ERROR] center 未在超时时间内就绪
    popd
    goto :failed
)

echo   -^> [Stage 3/4] 启动跨服地图服与 10 个传奇区服（map1 / game1~game10）...
docker compose up -d --force-recreate --no-deps map1 game1 game2 game3 game4 game5 game6 game7 game8 game9 game10
if errorlevel 1 (
    echo [ERROR] 业务服启动失败
    popd
    goto :failed
)

echo      等待 map1 与 game1~game10 监听端口就绪...
call :wait_tcp_ports "map1:%HOST_PORT_MAP1_RPC%,game1:%HOST_PORT_GAME1%,game2:%HOST_PORT_GAME2%,game3:%HOST_PORT_GAME3%,game4:%HOST_PORT_GAME4%,game5:%HOST_PORT_GAME5%,game6:%HOST_PORT_GAME6%,game7:%HOST_PORT_GAME7%,game8:%HOST_PORT_GAME8%,game9:%HOST_PORT_GAME9%,game10:%HOST_PORT_GAME10%" 120
if errorlevel 1 (
    echo [ERROR] 部分业务服未在超时时间内就绪
    popd
    goto :failed
)

echo   -^> [Stage 4/4] 启动入口服与运维服（portal / insight）...
docker compose up -d --force-recreate --no-deps portal insight
if errorlevel 1 (
    echo [ERROR] portal / insight 启动失败
    popd
    goto :failed
)

echo      等待 portal 发现全部业务节点（center=1 / map=1 / game=10）且 insight 就绪...
call :wait_portal_and_insight 120
if errorlevel 1 (
    echo [ERROR] portal 或 insight 未在超时时间内完成全集群就绪校验
    popd
    goto :failed
)

popd

echo.
echo [SUCCESS] 传奇 MMO 10 服全集群已按依赖顺序启动并校验就绪！
echo   Servers : http://127.0.0.1:%HOST_PORT_PORTAL%/servers
echo   Health  : http://127.0.0.1:%HOST_PORT_PORTAL%/health
echo   Insight : http://127.0.0.1:%HOST_PORT_INSIGHT%/api/game-time
echo   Nacos   : http://127.0.0.1:%HOST_PORT_NACOS%
set "EXIT_CODE=0"
goto :finish

:wait_infra
powershell -NoProfile -Command ^
    "$deadline = (Get-Date).AddSeconds(90);" ^
    "$mongoOk = $false; $redisOk = $false; $nacosOk = $false;" ^
    "while ((Get-Date) -lt $deadline) {" ^
    "  if (-not $mongoOk) {" ^
    "    $out = (& docker compose exec -T mongodb mongo --port 37017 --quiet --eval 'db.runCommand({ ping: 1 }).ok' 2>$null | Out-String).Trim();" ^
    "    if ($LASTEXITCODE -eq 0 -and $out -eq '1') { $mongoOk = $true; Write-Host '      [OK] mongodb 已就绪'; }" ^
    "  }" ^
    "  if (-not $redisOk) {" ^
    "    try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', %HOST_PORT_REDIS%, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(500)) { $c.EndConnect($ar); $redisOk = $true; Write-Host '      [OK] redis 已就绪'; }; $c.Close() } catch {}" ^
    "  }" ^
    "  if (-not $nacosOk) {" ^
    "    try {" ^
    "      $resp = Invoke-WebRequest -Uri 'http://127.0.0.1:%HOST_PORT_NACOS_HTTP%/nacos/' -UseBasicParsing -TimeoutSec 2;" ^
    "      if ($resp.StatusCode -eq 200) {" ^
    "        $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', %HOST_PORT_NACOS_GRPC%, $null, $null);" ^
    "        if ($ar.AsyncWaitHandle.WaitOne(500)) { $c.EndConnect($ar); $nacosOk = $true; Write-Host '      [OK] nacos 已就绪'; }; $c.Close();" ^
    "      }" ^
    "    } catch {}" ^
    "  }" ^
    "  if ($mongoOk -and $redisOk -and $nacosOk) { exit 0 }" ^
    "  Start-Sleep -Seconds 2;" ^
    "}" ^
    "Write-Host ('      [TIMEOUT] mongo=' + $mongoOk + ' redis=' + $redisOk + ' nacos=' + $nacosOk); exit 1"
exit /b %errorlevel%

:wait_tcp_ports
set "TARGET_LIST=%~1"
set "TIMEOUT_SEC=%~2"
powershell -NoProfile -Command ^
    "$targets = '%TARGET_LIST%'.Split(',') | ForEach-Object { $p = $_.Split(':'); @{ Name=$p[0]; Port=[int]$p[1]; Ready=$false } };" ^
    "$deadline = (Get-Date).AddSeconds(%TIMEOUT_SEC%);" ^
    "while ((Get-Date) -lt $deadline) {" ^
    "  $all = $true;" ^
    "  foreach ($t in $targets) {" ^
    "    if ($t.Ready) { continue }" ^
    "    try {" ^
    "      $c = New-Object System.Net.Sockets.TcpClient;" ^
    "      $ar = $c.BeginConnect('127.0.0.1', $t.Port, $null, $null);" ^
    "      if ($ar.AsyncWaitHandle.WaitOne(400)) { $c.EndConnect($ar); $t.Ready = $true; Write-Host ('      [OK] ' + $t.Name + ' (:' + $t.Port + ') 已就绪'); }" ^
    "      $c.Close();" ^
    "    } catch {}" ^
    "    if (-not $t.Ready) { $all = $false }" ^
    "  }" ^
    "  if ($all) { exit 0 }" ^
    "  Start-Sleep -Seconds 1;" ^
    "}" ^
    "$pending = ($targets | Where-Object { -not $_.Ready } | ForEach-Object { $_.Name + ':' + $_.Port }) -join ', ';" ^
    "Write-Host ('      [TIMEOUT] 未就绪节点: ' + $pending); exit 1"
exit /b %errorlevel%

:wait_portal_and_insight
set "TIMEOUT_SEC=%~1"
powershell -NoProfile -Command ^
    "$deadline = (Get-Date).AddSeconds(%TIMEOUT_SEC%);" ^
    "$insightOk = $false; $portalOk = $false; $lastSummary = '';" ^
    "while ((Get-Date) -lt $deadline) {" ^
    "  if (-not $insightOk) {" ^
    "    try { $r = Invoke-WebRequest -Uri 'http://127.0.0.1:%HOST_PORT_INSIGHT%/api/game-time' -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { $insightOk = $true; Write-Host '      [OK] insight 已就绪'; } } catch {}" ^
    "  }" ^
    "  if (-not $portalOk) {" ^
    "    try {" ^
    "      $h = Invoke-RestMethod -Uri 'http://127.0.0.1:%HOST_PORT_PORTAL%/health' -TimeoutSec 2;" ^
    "      $summary = 'center=' + $h.centerCount + '/1 map=' + $h.mapCount + '/1 game=' + $h.gameCount + '/10';" ^
    "      if ($summary -ne $lastSummary) { Write-Host ('      [WAIT] portal 集群发现进度: ' + $summary); $lastSummary = $summary; }" ^
    "      if ($h.centerCount -ge 1 -and $h.mapCount -ge 1 -and $h.gameCount -ge 10) { $portalOk = $true; Write-Host '      [OK] portal 已就绪且 1服~10服 + center + map1 全部注册在线'; }" ^
    "    } catch {}" ^
    "  }" ^
    "  if ($insightOk -and $portalOk) { exit 0 }" ^
    "  Start-Sleep -Seconds 2;" ^
    "}" ^
    "Write-Host ('      [TIMEOUT] insight=' + $insightOk + ' portal=' + $portalOk + ' (' + $lastSummary + ')'); exit 1"
exit /b %errorlevel%

:failed
echo.
echo ============================================================
echo   [FAILED] 启动脚本执行失败，请查看上方报错信息！
echo ============================================================
set "EXIT_CODE=1"

:finish
if "%NO_PAUSE%"=="0" (
    echo.
    echo 按任意键关闭窗口 . . .
    pause >nul
)
endlocal & exit /b %EXIT_CODE%
