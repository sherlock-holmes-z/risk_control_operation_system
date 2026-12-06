# Issue tracker：GitHub

本仓库的 issue 与 spec 记录在 GitHub issues 中。所有操作统一使用 `gh` CLI。

## 约定

- **创建 issue**：`gh issue create --title "..." --body "..."`。多行正文用 heredoc。
- **读取 issue**：`gh issue view <number> --json number,title,body,labels,comments`。
- **列出 issue**：`gh issue list --state open --json number,title,body,labels,comments --jq '[.[] | {number, title, body, labels: [.labels[].name], comments: [.comments[].body]}]'`，再按需加 `--label` 与 `--state` 过滤。
- **把 issue 设为某个父 issue 的子 issue**：`gh issue create --parent <parent> ...`，或事后 `gh issue edit <parent> --add-sub-issue <child>`（需 `gh` 2.94+）。旧版 `gh`：`gh api --method POST repos/<owner>/<repo>/issues/<parent>/sub_issues -F sub_issue_id=<child-db-id>`（数据库 id，见下方**阻塞关系**）。若不支持子 issue，就在子 issue 正文顶部写 `Part of #<parent>`。
- **阻塞关系**：用 GitHub 原生的 issue 依赖，这是规范且 UI 可见的表示。用 `gh issue create --blocked-by <n>,<n> ...` 或 `gh issue edit <child> --add-blocked-by <blocker>` 加边（需 `gh` 2.94+）。旧版 `gh`：`gh api --method POST repos/<owner>/<repo>/issues/<child>/dependencies/blocked_by -F issue_id=<blocker-db-id>`，其中 `<blocker-db-id>` 是阻塞方的数字**数据库 id**（`gh api repos/<owner>/<repo>/issues/<n> --jq .id`，**不是** `#number`，也不是 `node_id`）。若依赖功能不可用，退化为在子 issue 正文顶部写 `Blocked by: #<n>, #<n>`。所有阻塞 issue 关闭后，该 ticket 视为解除阻塞。
- **统计未关闭的阻塞数**：`gh api repos/<owner>/<repo>/issues/<n> --jq .issue_dependencies_summary.blocked_by`（只计未关闭；为 0 表示可以开工）。`gh issue view <n> --json blockedBy` 也会列出已关闭的阻塞项，需要过滤：`--jq '[.blockedBy.nodes[] | select(.state == "OPEN")] | length'`。
- **评论 issue**：`gh issue comment <number> --body "..."`
- **打标签 / 去标签**：`gh issue edit <number> --add-label "..."` / `--remove-label "..."`
- **关闭**：先用 `gh issue comment <number> --body "..."` 说明，再 `gh issue close <number>`。对已关闭的 issue 用 `gh issue close --comment` 会丢掉评论，但仍返回 0。

仓库信息由 `git remote -v` 推断；在 clone 目录内运行时 `gh` 会自动识别。

只往用户自己的仓库提 issue。除非你拥有 `mattpocock/skills`（本套 skill 的来源仓库），否则绝不要往那里提。在 fork 中 `gh` 可能默认指向 upstream 父仓库，所以本会话第一次 `gh issue create` 之前，先 `gh repo view --json nameWithOwner` 确认目标，若不是你的仓库就与用户确认。

## PR 作为 triage 入口

**PRs as a request surface: no**。_（若本仓库把外部 PR 当作需求入口，改为 `yes`；`/triage` 会读这个开关。）_

设为 `yes` 时，PR 走与 issue 相同的标签与状态，使用对应的 `gh pr` 命令：

- **读取 PR**：`gh pr view <number>`，然后 `gh pr view <number> --comments`（非 TTY 下 `--comments` 只打印评论、不含正文），diff 用 `gh pr diff <number>`。
- **列出待 triage 的外部 PR**：`gh api --paginate 'repos/{owner}/{repo}/pulls?state=open' --jq '.[] | select(.author_association | IN("OWNER","MEMBER","COLLABORATOR") | not) | {number, title, author: .user.login, author_association, labels: [.labels[].name]}'`。
- **评论 / 打标签 / 关闭**：`gh pr comment`、`gh pr edit --add-label`/`--remove-label`、`gh pr close`。

GitHub 的 issue 与 PR 共用一个编号空间，所以裸写 `#42` 可能是两者之一：先用 `gh pr view 42` 解析，失败再回退到 `gh issue view 42`。

## 当 skill 说“发布到 issue tracker”

创建一条 GitHub issue。

## 当 skill 说“取出相关 ticket”

按上文**读取 issue**操作。

## Wayfinding 操作

供 `/wayfinder` 使用。**map** 是一条 issue，**子 ticket** 是它的子 issue。

- **Map**：单条 issue，标签 `wayfinder:map`，正文承载 Notes / Decisions-so-far / Fog。`gh issue create --label wayfinder:map`。
- **子 ticket**：作为 GitHub 子 issue 链接到 map（见**把 issue 设为某个父 issue 的子 issue**）。若子 issue 不可用，就把子 ticket 加进 map 正文的任务列表，并在子 ticket 正文顶部写 `Part of #<map>`。标签：`wayfinder:<type>`（`research`/`prototype`/`grilling`/`task`）。被认领后，指派给负责推进的开发者。
- **阻塞**：见**约定**下的**阻塞关系**。
- **前沿查询**：列出 map 的未关闭子 issue（`gh issue list --state open`，范围限定为 map 的子 issue / 任务列表），剔除有未关闭阻塞项的（见**统计未关闭的阻塞数**，或 `Blocked by` 行里的未关闭 issue）以及已有指派人的；按 map 顺序取第一个。
- **认领**：`gh issue edit <n> --add-assignee @me`，这是本会话的第一次写操作。
- **解决**：`gh issue comment <n> --body "<答案>"`，然后 `gh issue close <n>`，再把上下文指针（要点 + 链接）追加到 map 的 Decisions-so-far。
