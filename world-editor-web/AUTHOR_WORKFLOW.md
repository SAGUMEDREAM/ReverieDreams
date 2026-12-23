# 作者工作流与离线入口

日常网页、AI 在线 CLI、MCP、导入/同步和恢复流程请看 [WORKBENCH.md](WORKBENCH.md)。本页保留离线检查点用法；离线发布前关闭同一作者副本的所有编辑器。

```powershell
node world-editor-web/author-cli.mjs --help
node world-editor-web/author-cli.mjs inspect-world path/to/source/map.json
node world-editor-web/author-cli.mjs inspect-region path/to/source/map.json 100,0,200,131,127,231
node world-editor-web/author-cli.mjs begin request.json
node world-editor-web/author-cli.mjs apply path/to/job.json operations.json
node world-editor-web/author-cli.mjs preview path/to/job.json
node world-editor-web/author-cli.mjs validate path/to/job.json
node world-editor-web/author-cli.mjs commit path/to/job.json
node world-editor-web/author-cli.mjs revert path/to/job.json
node world-editor-web/author-cli.mjs recover path/to/job.json
```

`request.json`（替换为真实现场坐标）：

```json
{
  "map": "E:/CodeProject/JavaProject/ReverieDreams/.agent/workspaces/example/source/map.json",
  "job": "E:/CodeProject/JavaProject/ReverieDreams/.agent/workspaces/example/data/job.json",
  "bounds": [100,0,200,131,127,231],
  "anchorIds": ["example:house"],
  "layers": ["height","biome","surface"],
  "protectedRegions": [],
  "maxColumns": 262144
}
```

路径相对于命令工作目录；模板默认从 common 资源数据根读取，可显式指定 `templates`。锚点 allowlist 与图层 allowlist 至少有一项。`operations.json` 是 WORKBENCH 所列操作数组；批次失败不保存候选前半部分，同 key 重试不重复累加。

查询与预览不改地图；保存只更新指定作者源的实际变更图层和 map，不自动同步正式资源、运行 datagen、更新存档或发行包。保存/撤销核对全文件基线与所选模板，拒绝覆盖后续工作。图层保存使用文件集合事务，可按任务恢复中断；不要手删未知或仍在运行的锁。

CLI 返回 JSON；异常退出码1，validate 错误退出码2，成功退出码0。离线 CLI 不知道网页尚未保存的本地修改，所以日常 AI 工作使用同一服务上的 MCP / author-client.mjs。
