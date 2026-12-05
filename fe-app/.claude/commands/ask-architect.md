---
description: Ask the architect subagent a question and show its raw answer
argument-hint: <your architecture question>
---
Use the `architect` subagent to answer this question:

$ARGUMENTS

Rules for your reply:
1. Start with one line: "Agent used: architect".
2. Then return the architect's answer unchanged. Do not rewrite, shorten or add to it.
3. If the architect cited files or sections, keep those citations.
4. If the architect said the spec does not cover something, report that as is. Do not fill the gap yourself.
5. Do not answer from your own knowledge. If you cannot reach the architect, say so.
