# 本地 Gitea Action 镜像构建

工作流文件：`.gitea/workflows/publish-local-image.yml`

它会在 `master` 分支推送、Git 标签推送或手动执行时：

1. 构建旧版 WebUI、NextUI 和 Spring Boot 可执行 JAR。
2. 根据根目录 `Dockerfile` 构建 Komga 镜像。
3. 将镜像和多个标签写入 Gitea Runner 所连接的本地 Docker 守护进程。

该工作流只执行本地 `docker build` 和 `docker tag`，不会登录、访问或推送到任何 Docker Registry。

## Gitea 配置

可以在仓库的 **Settings → Actions → Variables** 中设置：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `LOCAL_IMAGE_NAME` | `komga` | 本地 Docker 镜像名称。 |

## 本地镜像标签

- `latest`：仅 `master` 分支构建。
- 分支名或标签名：例如 `master`、`v1.30.3`。
- `sha-<12位提交短 SHA>`。
- `build-<Gitea 运行编号>`。

## Runner 要求

Gitea Runner 需要安装 Docker CLI，并且 Docker CLI 必须能访问要保存镜像的本地 Docker 守护进程。工作流结束后，可以在该 Docker 主机上使用 `docker image ls komga` 查看镜像。
