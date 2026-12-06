# 领域文档

各个工程 skill 在探索代码库时，应当如何消费本仓库的领域文档。

## 探索之前，先读这些

- **`GLOSSARY.md`**（仓库根目录），或者
- **`GLOSSARY-MAP.md`**（仓库根目录，若存在）：它指向每个上下文各自的 `GLOSSARY.md`，把与当前话题相关的逐个读完。
- **`docs/adr/`**：读那些涉及你即将动手区域的 ADR。多上下文仓库还要检查 `src/<context>/docs/adr/` 里的上下文级决策。

如果这些文件不存在，**静默继续**。不要提它们的缺失，也不要主动建议提前创建。`/domain-modeling` skill（经由 `/grill-with-docs` 与 `/improve-codebase-architecture` 触达）会在术语或决策真正定下来时惰性生成它们。

## 文件结构

单上下文仓库（绝大多数仓库）：

```
/
├── GLOSSARY.md
├── docs/adr/
│   ├── 0001-event-sourced-orders.md
│   └── 0002-postgres-for-write-model.md
└── src/
```

多上下文仓库（根目录存在 `GLOSSARY-MAP.md`）：

```
/
├── GLOSSARY-MAP.md
├── docs/adr/                          ← 系统级决策
└── src/
    ├── ordering/
    │   ├── GLOSSARY.md
    │   └── docs/adr/                  ← 上下文级决策
    └── billing/
        ├── GLOSSARY.md
        └── docs/adr/
```

## 使用 glossary 的词汇

当你的产出要给某个领域概念命名时（issue 标题、重构提案、假设、测试名），使用 `GLOSSARY.md` 中定义的术语。不要漂移到 glossary 明确规避的同义词上。

如果你需要的概念还不在 glossary 里，这是一个信号：要么你在发明项目没用过的说法（重新考虑），要么这里确实有缺口（记下来交给 `/domain-modeling`）。

## 标记 ADR 冲突

如果你的产出与已有 ADR 相矛盾，显式指出来，而不是默默覆盖：

> _与 ADR-0007（event-sourced orders）矛盾，但值得重新讨论，因为……_
