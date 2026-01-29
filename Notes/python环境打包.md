# Python 3.12 便携式环境打包指南

## 概述

本文档记录了如何使用 Docker 构建一个兼容 glibc 2.17 的便携式 Python 3.12 环境，适用于在 EMR/Hadoop 集群等 Linux 环境中运行 Python 脚本。

## 环境信息

| 项目 | 版本/信息 |
|------|-----------|
| 基础镜像 | `quay.io/pypa/manylinux2014_x86_64` |
| Python | 3.12.12 |
| glibc 兼容性 | >= 2.17 (CentOS 7+) |
| OpenSSL | 3.5.4 |
| SQLite | 3.51.1 |
| 最终包大小 | ~192 MB |

## 依赖包列表

### 实际安装的包版本

| 包名 | 版本 | 说明 |
|------|------|------|
| pandas | 2.3.2 | 数据处理 |
| numpy | 2.2.6 | 数值计算 |
| scikit-learn | 1.7.2 | 机器学习 |
| xgboost | 3.0.5 | 梯度提升 |
| lightgbm | 4.6.0 | 梯度提升 (源码编译) |
| matplotlib | 3.10.8 | 可视化 |
| seaborn | 0.13.2 | 统计可视化 |
| plotly | 6.5.0 | 交互式可视化 |
| joblib | 1.5.3 | 持久化/并行 |
| SQLAlchemy | 2.0.45 | ORM |
| pymysql | 1.1.2 | MySQL 驱动 |
| pyhive | 0.7.0 | Hive 连接 |
| thrift | 0.22.0 | Thrift 协议 (源码编译) |
| thrift_sasl | 0.4.3 | SASL 认证 |
| pure-sasl | 0.6.2 | SASL 实现 |
| python-dotenv | 1.2.1 | 环境变量 |
| tqdm | 4.67.1 | 进度条 |
| scipy | 1.16.3 | 科学计算 |
| pillow | 12.1.0 | 图像处理 |
| contourpy | 1.3.2 | 等高线 |
| fonttools | 4.61.1 | 字体处理 |
| kiwisolver | 1.4.9 | 约束求解 |
| cycler | 0.12.1 | 样式循环 |
| pyparsing | 3.3.1 | 解析器 |
| greenlet | 3.2.4 | 协程 |
| narwhals | 2.14.0 | DataFrame 兼容层 |
| typing-extensions | 4.15.0 | 类型提示 |
| python-dateutil | 2.9.0.post0 | 日期处理 |
| pytz | 2025.2 | 时区 |
| tzdata | 2025.3 | 时区数据 |
| six | 1.17.0 | Python 2/3 兼容 |
| threadpoolctl | 3.6.0 | 线程池控制 |
| future | 1.0.0 | Python 2/3 兼容 |

## Dockerfile

```dockerfile
# 使用 manylinux2014 镜像 (基于 CentOS 7, glibc 2.17)
FROM quay.io/pypa/manylinux2014_x86_64

WORKDIR /build

# 复制 requirements 文件
COPY requirements.txt .

# 复制完整的 Python 3.12 环境
RUN cp -r /opt/python/cp312-cp312 /build/python_packages

# 复制所有必要的动态库
RUN mkdir -p /build/python_packages/lib && \
    # OpenSSL 库
    find /opt/_internal -name "libssl.so.3" -exec cp -L {} /build/python_packages/lib/ \; && \
    find /opt/_internal -name "libcrypto.so.3" -exec cp -L {} /build/python_packages/lib/ \; && \
    # SQLite 库
    find /opt/_internal -name "libsqlite3.so*" -exec cp -L {} /build/python_packages/lib/ \; && \
    # 如果 /opt/_internal 没有，从系统目录查找
    (ls /build/python_packages/lib/libsqlite3.so* 2>/dev/null || \
        cp -L /usr/lib64/libsqlite3.so* /build/python_packages/lib/ 2>/dev/null || \
        cp -L /lib64/libsqlite3.so* /build/python_packages/lib/) && \
    # 创建符号链接
    cd /build/python_packages/lib && \
    (ls libsqlite3.so 2>/dev/null || ln -sf libsqlite3.so.0* libsqlite3.so 2>/dev/null || true)

# 设置环境变量
ENV PATH="/build/python_packages/bin:$PATH"
ENV LD_LIBRARY_PATH="/build/python_packages/lib:$LD_LIBRARY_PATH"

# 安装依赖
RUN /build/python_packages/bin/pip install --upgrade pip && \
    /build/python_packages/bin/pip install -r requirements.txt --no-cache-dir --prefer-binary

# 创建包装脚本（自动设置 LD_LIBRARY_PATH）
RUN mv /build/python_packages/bin/python3.12 /build/python_packages/bin/python3.12.real && \
    echo '#!/bin/bash' > /build/python_packages/bin/python3.12 && \
    echo 'SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"' >> /build/python_packages/bin/python3.12 && \
    echo 'export LD_LIBRARY_PATH="$SCRIPT_DIR/lib:$LD_LIBRARY_PATH"' >> /build/python_packages/bin/python3.12 && \
    echo 'exec "$SCRIPT_DIR/bin/python3.12.real" "$@"' >> /build/python_packages/bin/python3.12 && \
    chmod +x /build/python_packages/bin/python3.12

# 验证库文件
RUN echo "=== Bundled libraries ===" && \
    ls -la /build/python_packages/lib/

# 创建 zip 包
RUN /build/python_packages/bin/python3.12.real -c "import shutil; shutil.make_archive('python3.12', 'zip', '/build', 'python_packages'); print('Created python3.12.zip')"

# 验证
RUN ls -lh /build/python3.12.zip && \
    echo "=== Testing imports ===" && \
    LD_LIBRARY_PATH=/build/python_packages/lib /build/python_packages/bin/python3.12.real -c "import ssl; import sqlite3; print('SSL OK:', ssl.OPENSSL_VERSION); print('SQLite OK:', sqlite3.sqlite_version)"

CMD ["cp", "/build/python3.12.zip", "/output/"]
```

## 构建命令

```bash
# 构建 Docker 镜像
docker build --no-cache -f Dockerfile.manylinux -t py4model-builder .

# 提取 zip 文件
docker create --name py4model-temp py4model-builder
docker cp py4model-temp:/build/python3.12.zip ./python3.12.zip
docker rm py4model-temp
```

## 打包结构

解压后的目录结构：

```
python_packages/
├── bin/
│   ├── python3.12          # 包装脚本 (自动设置 LD_LIBRARY_PATH)
│   ├── python3.12.real     # 真实的 Python 解释器
│   ├── python3 -> python3.12
│   ├── python -> python3
│   ├── pip
│   └── ...
├── lib/
│   ├── libssl.so.3         # OpenSSL 库
│   ├── libcrypto.so.3      # OpenSSL 加密库
│   ├── libsqlite3.so       # SQLite 库
│   ├── libsqlite3.so.0
│   ├── libsqlite3.so.3.51.1
│   └── python3.12/
│       └── site-packages/  # 所有 pip 安装的包
└── include/
    └── python3.12/
```

## 使用方法

### 上传到 OSS

建议使用web UI上传
```bash
hadoop fs -put -f python3.12.zip oss://bigdata-data-prod/python3/python3.12.zip
```


### 在 EMR 脚本中使用

```bash
#!/bin/bash
set -e

OSS_ENV_ZIP="oss://bigdata-data-prod/python3/python3.12.zip"
LOCAL_ZIP="/tmp/ltv-env.zip"
SCRIPT_OSS="oss://bigdata-data-prod/CustomerLTVPredict"
SCRIPT_LOCAL="/tmp/CustomerLTVPredict"

# 下载 Python 环境和脚本
hadoop fs -get "$OSS_ENV_ZIP" "$LOCAL_ZIP"
hadoop fs -get "$SCRIPT_OSS" "$SCRIPT_LOCAL"

# 解压 Python 环境
unzip -q "$LOCAL_ZIP" -d /tmp

# 运行脚本
/tmp/python_packages/bin/python3.12 "$SCRIPT_LOCAL/main.py" --prediction-date 2026-01-04
```

## 常见问题

### 1. libssl.so.3: cannot open shared object file

**原因**: Python 3.12 链接到 OpenSSL 3.x，目标环境没有该库。

**解决**: 在打包时将 `libssl.so.3` 和 `libcrypto.so.3` 一起打包到 `lib/` 目录，并通过包装脚本设置 `LD_LIBRARY_PATH`。

### 2. libsqlite3.so: cannot open shared object file

**原因**: Python 的 sqlite3 模块需要 libsqlite3 动态库。

**解决**: 同样将 `libsqlite3.so*` 打包到 `lib/` 目录。

### 3. 为什么使用 manylinux2014 镜像？

- 基于 CentOS 7，glibc 2.17
- 广泛兼容大多数 Linux 发行版
- 包含预编译的多版本 Python
- PyPA 官方维护，专为打包设计

### 4. 如何添加新的依赖？

1. 修改 `requirements.txt`
2. 重新运行构建命令
3. 上传新的 zip 包到 OSS

## 注意事项

1. **动态库兼容性**: 如果遇到其他 `lib*.so` 缺失的错误，需要在 Dockerfile 中添加对应库的复制命令。

2. **包装脚本**: `python3.12` 是一个 bash 脚本而非真正的 Python 二进制，它会：
   - 自动计算自身位置
   - 设置 `LD_LIBRARY_PATH` 指向 `lib/` 目录
   - 执行真正的 `python3.12.real`

3. **LightGBM/Thrift**: 这两个包没有 manylinux2014 预编译 wheel，会从源码编译，构建时间较长（约 2-3 分钟）。

4. **包大小**: 完整包约 192MB，包含 Python 解释器、标准库、所有依赖和必要的系统库。

## 构建日期

- 文档创建: 2026-01-05
- Python 版本: 3.12.12
- 基础镜像: manylinux2014 (最新)
