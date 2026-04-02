---
name: add-item-count-to-all-pages
overview: 为所有缺少"共 X 条"显示的分页表格页面添加总数显示，并修复 RecordingCenter.vue 的重复显示 bug。
todos:
  - id: fix-schedule-app-list
    content: 为 ScheduleCenter 和 ApplicationList 添加"共 X 条"总数显示
    status: completed
  - id: fix-suite-dash
    content: 为 SuiteCenter 和 Dashboard 添加"共 X 条"总数显示
    status: completed
  - id: fix-recording-dup
    content: 修复 RecordingCenter 重复显示"共 X 条"的问题
    status: completed
---

## Product Overview

为所有带分页的列表页面统一添加"共 X 条"总数显示，保持 UI 一致性。

## Core Features

- 为 Dashboard、ScheduleCenter、SuiteCenter、ApplicationList 四个页面添加"共 X 条"总数显示
- 修复 RecordingCenter.vue 中"共 X 条"重复显示的问题（筛选栏和分页 prefix 插槽各有一处）

## Tech Stack

- Vue 3 + TypeScript + Naive UI
- 现有项目模式

## Implementation Approach

对于前端过滤分页的页面，统一采用相同模式：将内联 pagination 改为 reactive 对象并设置 `itemCount`，在 n-data-table 上方添加 `<span style="color:#999;font-size:13px">共 X 条</span>`。

对于 RecordingCenter.vue，移除第44行筛选栏中的重复显示，保留分页组件 prefix 插槽中的"共 X 条"。

## Implementation Notes

- 所有页面都是前端全量拉取数据后做 computed 过滤，直接用 `filteredData.length` 即可
- 样式统一使用 `style="color:#999;font-size:13px"`，与已有页面保持一致
- ScheduleCenter 和 ApplicationList 目前使用内联 pagination 对象，需要改为 reactive 并添加 itemCount

## Directory Structure

```
frontend/src/views/
├── dashboard/Dashboard.vue        # [MODIFY] 添加每日明细和抽屉任务的"共 X 条"
├── schedule/ScheduleCenter.vue    # [MODIFY] 添加定时任务列表的"共 X 条"
├── suites/SuiteCenter.vue         # [MODIFY] 添加套件列表和执行历史的"共 X 条"
├── applications/ApplicationList.vue # [MODIFY] 添加应用列表的"共 X 条"
└── recording/RecordingCenter.vue  # [MODIFY] 移除重复的"共 X 条"
```