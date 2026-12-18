#!/usr/bin/env node
/**
 * 行测专项专题资料库导入脚本
 *
 * 功能：
 *   1. 解析 D:/Project/DocProjects/xingcezhenti 下的模块 Markdown；
 *   2. 将题目图片/公式图上传到 COS（对象键 xingce-special/images/...）；
 *   3. 将数据库中旧图片路径统一改写为 /media/xingce-special/images/...；
 *   4. 以可重复执行的方式重建 blog_xingce_special_material / question 数据。
 *
 * 用法（PowerShell）：
 *   node scripts/import-xingce-special.mjs
 *   node scripts/import-xingce-special.mjs --skip-images
 *   node scripts/import-xingce-special.mjs --images-only
 *   node scripts/import-xingce-special.mjs --source D:/Project/DocProjects/xingcezhenti
 *
 * 环境变量（可放大项目根目录 .env，也可由进程环境覆盖）：
 *   COS_SECRET_ID / COS_SECRET_KEY / COS_BUCKET / COS_REGION / COS_PUBLIC_BASE_URL
 *   DB_HOST / DB_PORT / DB_USERNAME / DB_PASSWORD / DB_NAME / MYSQL_BIN
 */
import fs from 'node:fs'
import path from 'node:path'
import crypto from 'node:crypto'
import https from 'node:https'
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const PROJECT_ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const DEFAULT_SOURCE = 'D:/Project/DocProjects/xingcezhenti'
const IMAGE_ROOTS = ['题目图', '公式图']
const IMAGE_SLUGS = { '题目图': 'question', '公式图': 'formula' }
const MEDIA_PREFIX = 'xingce-special/images'
const MODULE_DEFS = [
  { dir: '01-政治理论', name: '政治理论', key: 'politics' },
  { dir: '02-常识判断', name: '常识判断', key: 'common' },
  { dir: '03-言语理解与表达', name: '言语理解与表达', key: 'verbal' },
  { dir: '04-数量关系', name: '数量关系', key: 'math' },
  { dir: '05-判断推理', name: '判断推理', key: 'judgment' },
  { dir: '06-资料分析', name: '资料分析', key: 'data' }
]
const TOPIC_DEFS = [
  ['new-thought', 'politics', '新思想'],
  ['current-affairs', 'politics', '时事政治'],
  ['marxism', 'politics', '马克思主义'],
  ['mao-theory', 'politics', '毛中特'],
  ['humanities', 'common', '人文常识'],
  ['science', 'common', '科技常识'],
  ['law', 'common', '法律常识'],
  ['geography', 'common', '地理国情'],
  ['economy', 'common', '经济常识'],
  ['fragment', 'verbal', '片段阅读'],
  ['logic-fill', 'verbal', '逻辑填空'],
  ['expression', 'verbal', '语句表达'],
  ['math-operation', 'math', '数学运算'],
  ['logic-judge', 'judgment', '逻辑判断'],
  ['analogy', 'judgment', '类比推理'],
  ['definition', 'judgment', '定义判断'],
  ['figure', 'judgment', '图形推理'],
  ['comprehensive', 'data', '综合'],
  ['growth', 'data', '增长'],
  ['proportion', 'data', '比重'],
  ['average', 'data', '平均数'],
  ['multiple', 'data', '倍数']
]
const TOPIC_BY_NAME = new Map(TOPIC_DEFS.map(([id, moduleKey, name]) => [name, { id, moduleKey, name }]))
const EXPECTED_TOTAL = 8418
const EXPECTED_TOPIC_COUNTS = {
  '新思想': 666, '时事政治': 241, '马克思主义': 78, '毛中特': 26,
  '人文常识': 449, '科技常识': 209, '法律常识': 126, '地理国情': 62, '经济常识': 36,
  '片段阅读': 955, '逻辑填空': 815, '语句表达': 262,
  '数学运算': 951,
  '逻辑判断': 651, '类比推理': 582, '定义判断': 581, '图形推理': 497,
  '综合': 553, '增长': 394, '比重': 195, '平均数': 85, '倍数': 4
}

function parseArgs(argv) {
  const options = {
    source: DEFAULT_SOURCE,
    skipImages: false,
    skipDb: false,
    imagesOnly: false,
    dryRun: false,
    limitImages: 0,
    concurrency: 12,
    mysqlBin: ''
  }
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i]
    if (arg === '--source') options.source = argv[++i]
    else if (arg === '--skip-images') options.skipImages = true
    else if (arg === '--skip-db') options.skipDb = true
    else if (arg === '--images-only') options.imagesOnly = true
    else if (arg === '--dry-run') options.dryRun = true
    else if (arg === '--limit-images') options.limitImages = Number(argv[++i]) || 0
    else if (arg === '--concurrency') options.concurrency = Math.max(1, Math.min(32, Number(argv[++i]) || 12))
    else if (arg === '--mysql-bin') options.mysqlBin = argv[++i]
    else if (arg === '--help' || arg === '-h') {
      console.log('用法: node scripts/import-xingce-special.mjs [--source <dir>] [--skip-images] [--skip-db] [--images-only] [--dry-run] [--limit-images N] [--concurrency N] [--mysql-bin <path>]')
      process.exit(0)
    } else {
      throw new Error(`未知参数: ${arg}`)
    }
  }
  return options
}

function loadEnvFile(filePath) {
  if (!fs.existsSync(filePath)) return {}
  const env = {}
  for (const rawLine of fs.readFileSync(filePath, 'utf8').split(/\r?\n/)) {
    const line = rawLine.trim()
    if (!line || line.startsWith('#')) continue
    const match = line.match(/^([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$/)
    if (!match) continue
    let value = match[2].trim()
    if ((value.startsWith('"') && value.endsWith('"')) || (value.startsWith("'") && value.endsWith("'"))) {
      value = value.slice(1, -1)
    }
    env[match[1]] = value
  }
  return env
}

function encodeRfc3986(value) {
  return encodeURIComponent(String(value)).replace(/[!'()*]/g, c => `%${c.charCodeAt(0).toString(16).toUpperCase()}`)
}

function encodeObjectPath(objectKey) {
  return '/' + String(objectKey).split('/').map(encodeRfc3986).join('/')
}

function hmacSha1(key, content) {
  return crypto.createHmac('sha1', key).update(content, 'utf8').digest('hex')
}

function sha1Hex(content) {
  return crypto.createHash('sha1').update(content, 'utf8').digest('hex')
}

function buildCosAuthorization({ method, objectKey, host, secretId, secretKey, now = Math.floor(Date.now() / 1000) }) {
  const signTime = `${now - 120};${now + 900}`
  const keyTime = signTime
  const signKey = hmacSha1(secretKey, keyTime)
  const headerList = 'host;x-cos-acl'
  const headers = `host=${encodeRfc3986(host)}&x-cos-acl=public-read`
  const httpString = `${method.toLowerCase()}\n${encodeObjectPath(objectKey)}\n\n${headers}\n`
  const stringToSign = `sha1\n${signTime}\n${sha1Hex(httpString)}\n`
  const signature = hmacSha1(signKey, stringToSign)
  return `q-sign-algorithm=sha1&q-ak=${secretId}&q-sign-time=${signTime}&q-key-time=${keyTime}&q-header-list=${headerList}&q-url-param-list=&q-signature=${signature}`
}

function contentTypeFor(filename) {
  const ext = path.extname(filename).toLowerCase()
  if (ext === '.jpg' || ext === '.jpeg') return 'image/jpeg'
  if (ext === '.gif') return 'image/gif'
  if (ext === '.webp') return 'image/webp'
  return 'image/png'
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

async function existsOnCos(publicBaseUrl, objectKey) {
  const target = `${String(publicBaseUrl || '').replace(/\/+$/, '')}${encodeObjectPath(objectKey)}`
  if (!target) return false
  try {
    const response = await fetch(target, { method: 'HEAD' })
    return response.ok
  } catch {
    return false
  }
}

function putObjectToCos({ agent, host, objectKey, body, filename, secretId, secretKey }) {
  return new Promise((resolve, reject) => {
    const authorization = buildCosAuthorization({ method: 'put', objectKey, host, secretId, secretKey })
    const req = https.request({
      agent,
      hostname: host,
      port: 443,
      path: encodeObjectPath(objectKey),
      method: 'PUT',
      headers: {
        Host: host,
        Authorization: authorization,
        'x-cos-acl': 'public-read',
        'Content-Type': contentTypeFor(filename),
        'Content-Length': body.length
      }
    }, res => {
      let responseBody = ''
      res.setEncoding('utf8')
      res.on('data', chunk => { responseBody += chunk })
      res.on('end', () => {
        if (res.statusCode === 200 || res.statusCode === 204) resolve()
        else reject(new Error(`COS PUT ${res.statusCode}: ${responseBody.slice(0, 300)}`))
      })
    })
    req.on('error', reject)
    req.setTimeout(30000, () => req.destroy(new Error('COS 上传超时')))
    req.end(body)
  })
}

function listImageFiles(sourceRoot) {
  const base = path.join(sourceRoot, '90-图片')
  const files = []
  for (const dirName of IMAGE_ROOTS) {
    const dirPath = path.join(base, dirName)
    if (!fs.existsSync(dirPath)) continue
    for (const filename of fs.readdirSync(dirPath).sort()) {
      const localPath = path.join(dirPath, filename)
      if (!fs.statSync(localPath).isFile()) continue
      files.push({ dirName, slug: IMAGE_SLUGS[dirName] || 'other', filename, localPath })
    }
  }
  return files
}

async function uploadImages({ sourceRoot, env, options }) {
  const secretId = env.COS_SECRET_ID || process.env.COS_SECRET_ID || ''
  const secretKey = env.COS_SECRET_KEY || process.env.COS_SECRET_KEY || ''
  const bucket = env.COS_BUCKET || process.env.COS_BUCKET || ''
  const region = env.COS_REGION || process.env.COS_REGION || ''
  const publicBaseUrl = env.COS_PUBLIC_BASE_URL || process.env.COS_PUBLIC_BASE_URL || ''
  if (!secretId || !secretKey || !bucket || !region || !publicBaseUrl) {
    throw new Error('缺少 COS 配置；请检查 .env 的 COS_SECRET_ID / COS_SECRET_KEY / COS_BUCKET / COS_REGION / COS_PUBLIC_BASE_URL')
  }

  let files = listImageFiles(sourceRoot)
  if (options.limitImages > 0) files = files.slice(0, options.limitImages)
  const host = `${bucket}.cos.${region}.myqcloud.com`
  const agent = new https.Agent({ keepAlive: true, maxSockets: options.concurrency })
  let cursor = 0
  let uploaded = 0
  let skipped = 0
  let failed = 0
  const failures = []

  async function uploadOne(item) {
    const objectKey = `${MEDIA_PREFIX}/${item.slug}/${item.filename}`
    if (await existsOnCos(publicBaseUrl, objectKey)) {
      skipped++
      return
    }
    const body = fs.readFileSync(item.localPath)
    let lastError
    for (let attempt = 1; attempt <= 3; attempt++) {
      try {
        await putObjectToCos({ agent, host, objectKey, body, filename: item.filename, secretId, secretKey })
        uploaded++
        return
      } catch (error) {
        lastError = error
        if (attempt < 3) await sleep(300 * attempt)
      }
    }
    failed++
    failures.push({ objectKey, message: lastError?.message || String(lastError) })
  }

  async function worker() {
    while (true) {
      const index = cursor++
      if (index >= files.length) return
      await uploadOne(files[index])
      const done = uploaded + skipped + failed
      if (done % 200 === 0 || done === files.length) {
        console.log(`[图片] ${done}/${files.length} · 上传 ${uploaded} · 已存在 ${skipped} · 失败 ${failed}`)
      }
    }
  }

  console.log(`[图片] 待处理 ${files.length} 张，并发 ${options.concurrency}`)
  await Promise.all(Array.from({ length: options.concurrency }, () => worker()))
  agent.destroy()
  if (failed > 0) {
    console.error('[图片] 部分上传失败：')
    for (const failure of failures.slice(0, 20)) console.error(`  - ${failure.objectKey}: ${failure.message}`)
    throw new Error(`图片上传失败 ${failed} 张`)
  }
  console.log(`[图片] 完成：上传 ${uploaded}，已存在 ${skipped}`)
}

function parseFrontmatter(text) {
  const match = text.match(/^---\r?\n([\s\S]*?)\r?\n---\r?\n?/)
  if (!match) return {}
  const result = {}
  for (const line of match[1].split(/\r?\n/)) {
    const item = line.match(/^([^:]+):\s*"(.*)"\s*$/)
    if (item) result[item[1].trim()] = item[2].replace(/\\"/g, '"')
  }
  return result
}

function trimSeparatorLines(lines) {
  let end = lines.length
  while (end > 0) {
    const line = lines[end - 1].trim()
    if (!line || line === '---') end--
    else break
  }
  return lines.slice(0, end)
}

function rewriteMediaPaths(value) {
  return String(value || '').replace(
    /(src\s*=\s*["'])\.\.\/90-图片\/(题目图|公式图)\/([^"']+)(["'])/gi,
    (_, prefix, dirName, filename, suffix) => {
      return `${prefix}/media/${MEDIA_PREFIX}/${IMAGE_SLUGS[dirName] || 'other'}/${encodeRfc3986(filename)}${suffix}`
    }
  )
}

function parseQuestionBlock({ headingMatch, lines, meta, topic, sourceFile }) {
  let cleanedLines = trimSeparatorLines(lines)
  while (cleanedLines.length && !cleanedLines[0].trim()) cleanedLines.shift()

  const answerIndex = cleanedLines.findIndex(line => /^\*\*答案\*\*：/.test(line.trim()))
  if (answerIndex < 0) throw new Error(`未找到答案: ${sourceFile} ${headingMatch[0]}`)
  const answerMatch = cleanedLines[answerIndex].trim().match(/^\*\*答案\*\*：\s*(.+)$/)
  const answer = answerMatch ? answerMatch[1].trim() : ''

  const optionStart = cleanedLines.findIndex(line => /^-\s+\*\*[A-D]\*\*\./.test(line.trim()) || /^-\s+（选项）\[\]/.test(line.trim()))
  const stemEnd = optionStart >= 0 ? optionStart : answerIndex
  const stem = rewriteMediaPaths(cleanedLines.slice(0, stemEnd).join('\n').trim())

  const options = {}
  let optionless = false
  if (optionStart >= 0) {
    for (const rawLine of cleanedLines.slice(optionStart, answerIndex)) {
      const line = rawLine.trim()
      if (!line) continue
      if (/^-\s+（选项）\[\]/.test(line)) {
        optionless = true
        continue
      }
      const optionMatch = line.match(/^-\s+\*\*([A-D])\*\*\.\s*(.*)$/)
      if (!optionMatch) continue
      const letter = optionMatch[1]
      const optionText = optionMatch[2].replace(/\s*✅\s*$/u, '').trim()
      options[letter] = rewriteMediaPaths(optionText)
    }
  }

  const explanationMarker = cleanedLines.findIndex(line => /^\*\*官方解析\*\*/.test(line.trim()))
  let explanation = ''
  if (explanationMarker >= 0) {
    explanation = rewriteMediaPaths(trimSeparatorLines(cleanedLines.slice(explanationMarker + 1)).join('\n').trim())
  }

  const letters = answer.replace(/[^A-D]/g, '')
  const questionKind = optionless ? 'judge' : (letters.length > 1 ? 'multi' : 'single')
  return {
    topicId: topic.id,
    topicName: topic.name,
    moduleKey: topic.moduleKey,
    year: String(meta['年份'] || '').trim(),
    region: String(meta['地区'] || '').trim(),
    paperTitle: String(meta['试卷'] || '').trim(),
    qid: headingMatch[2],
    questionNo: Number(headingMatch[1]),
    questionKind,
    stem,
    options: JSON.stringify(options),
    answer,
    explanation,
    sourceFile
  }
}

function parseSource(sourceRoot) {
  if (!fs.existsSync(sourceRoot)) throw new Error(`题库目录不存在: ${sourceRoot}`)
  const materials = []
  const questions = []
  let materialSequence = 0
  const materialIdByKey = new Map()

  for (const moduleDef of MODULE_DEFS) {
    const moduleDir = path.join(sourceRoot, moduleDef.dir)
    if (!fs.existsSync(moduleDir)) throw new Error(`缺少模块目录: ${moduleDir}`)
    const files = fs.readdirSync(moduleDir)
      .filter(name => name.endsWith('.md') && name !== 'README.md')
      .sort((a, b) => a.localeCompare(b, 'zh-CN'))

    for (const filename of files) {
      const filePath = path.join(moduleDir, filename)
      const relativeFile = `${moduleDef.dir}/${filename}`
      const text = fs.readFileSync(filePath, 'utf8')
      const meta = parseFrontmatter(text)
      if (meta['模块'] && meta['模块'] !== moduleDef.name) {
        throw new Error(`模块 frontmatter 不一致: ${relativeFile} (${meta['模块']} != ${moduleDef.name})`)
      }

      let currentMaterial = null
      let materialLines = []
      let currentQuestion = null
      let questionLines = []

      const finalizeMaterial = () => {
        if (!currentMaterial) return
        const content = rewriteMediaPaths(trimSeparatorLines(materialLines).join('\n').trim())
        const sourceKey = crypto.createHash('sha1').update(`${relativeFile}#${currentMaterial.no}`).digest('hex')
        let materialId = materialIdByKey.get(sourceKey)
        if (!materialId) {
          materialId = ++materialSequence
          materialIdByKey.set(sourceKey, materialId)
          materials.push({
            id: materialId,
            sourceKey,
            title: `材料 ${currentMaterial.no}`,
            content,
            paperTitle: String(meta['试卷'] || filename.replace(/\.md$/, '')).trim(),
            moduleKey: moduleDef.key,
            materialNo: currentMaterial.no
          })
        }
        currentMaterial = { ...currentMaterial, id: materialId }
        materialLines = []
      }

      const finalizeQuestion = () => {
        if (!currentQuestion) return
        const parsed = parseQuestionBlock({
          headingMatch: currentQuestion.headingMatch,
          lines: questionLines,
          meta,
          topic: currentQuestion.topic,
          sourceFile: relativeFile
        })
        parsed.materialId = currentMaterial ? currentMaterial.id : null
        questions.push(parsed)
        currentQuestion = null
        questionLines = []
      }

      for (const line of text.split(/\r?\n/)) {
        const materialHeading = line.match(/^##\s+材料\s*(\d+)\s*$/)
        if (materialHeading) {
          finalizeQuestion()
          finalizeMaterial()
          currentMaterial = { no: Number(materialHeading[1]), id: null }
          materialLines = []
          continue
        }

        const questionHeading = line.match(/^#{2,3}\s+第\s*(\d+)\s*题\s*<sub>\s*qid\s*(\d+)\s*·\s*([^<]+?)\s*<\/sub>\s*$/)
        if (questionHeading) {
          finalizeQuestion()
          if (currentMaterial && currentMaterial.id === null && materialLines.length >= 0) {
            // 材料正文在遇到第一道题时结束，先落库；后续同材料题目继续引用该 ID。
            const pendingMaterial = currentMaterial
            finalizeMaterial()
            currentMaterial = pendingMaterial.id ? pendingMaterial : { ...pendingMaterial, id: materialIdByKey.get(crypto.createHash('sha1').update(`${relativeFile}#${pendingMaterial.no}`).digest('hex')) }
          }
          const topicName = questionHeading[3].trim()
          const topic = TOPIC_BY_NAME.get(topicName)
          if (!topic) throw new Error(`未知题型/专题: ${topicName} (${relativeFile})`)
          if (topic.moduleKey !== moduleDef.key) {
            throw new Error(`题型与模块不匹配: ${relativeFile} · ${topicName}`)
          }
          currentQuestion = { headingMatch: questionHeading, topic }
          questionLines = []
          continue
        }

        if (currentQuestion) questionLines.push(line)
        else if (currentMaterial) materialLines.push(line)
      }

      finalizeQuestion()
      finalizeMaterial()
    }
  }

  return { materials, questions }
}

function validateParsed(data) {
  const countsByTopic = {}
  const papers = new Set()
  const regions = new Set()
  for (const question of data.questions) {
    countsByTopic[question.topicName] = (countsByTopic[question.topicName] || 0) + 1
    if (question.paperTitle) papers.add(question.paperTitle)
    if (question.region) regions.add(question.region)
  }
  if (data.questions.length !== EXPECTED_TOTAL) {
    throw new Error(`题目总数不符: 解析 ${data.questions.length}，期望 ${EXPECTED_TOTAL}`)
  }
  for (const [name, expected] of Object.entries(EXPECTED_TOPIC_COUNTS)) {
    if ((countsByTopic[name] || 0) !== expected) {
      throw new Error(`专题题量不符: ${name} 解析 ${countsByTopic[name] || 0}，期望 ${expected}`)
    }
  }
  if (papers.size !== 72) throw new Error(`试卷数不符: ${papers.size}`)
  console.log(`[解析] 题目 ${data.questions.length}，材料 ${data.materials.length}，试卷 ${papers.size}，地区 ${regions.size}`)
  for (const moduleDef of MODULE_DEFS) {
    const count = data.questions.filter(q => q.moduleKey === moduleDef.key).length
    console.log(`  - ${moduleDef.name}: ${count}`)
  }
}

function sqlString(value) {
  if (value === null || value === undefined) return 'NULL'
  return "'" + String(value)
    .replace(/\\/g, '\\\\')
    .replace(/\0/g, '\\0')
    .replace(/\n/g, '\\n')
    .replace(/\r/g, '\\r')
    .replace(/\x1a/g, '\\Z')
    .replace(/'/g, "\\'") + "'"
}

function chunk(array, size) {
  const result = []
  for (let i = 0; i < array.length; i += size) result.push(array.slice(i, i + size))
  return result
}

function buildImportSql(data) {
  const parts = [
    'SET NAMES utf8mb4;',
    'SET SQL_MODE = \'NO_AUTO_VALUE_ON_ZERO\';',
    'START TRANSACTION;',
    'DELETE FROM blog_xingce_special_question;',
    'DELETE FROM blog_xingce_special_material;'
  ]
  for (const group of chunk(data.materials, 50)) {
    const values = group.map(m => `(${[
      m.id,
      sqlString(m.sourceKey),
      sqlString(m.title),
      sqlString(m.content),
      sqlString(m.paperTitle),
      sqlString(m.moduleKey),
      m.materialNo,
      'NOW()',
      'NOW()'
    ].join(', ')})`).join(',\n')
    parts.push('INSERT INTO blog_xingce_special_material (id, source_key, title, content, paper_title, module_key, material_no, create_time, update_time) VALUES\n' + values + ';')
  }
  data.questions.forEach((q, index) => { q.id = index + 1 })
  for (const group of chunk(data.questions, 40)) {
    const values = group.map(q => `(${[
      q.id,
      sqlString(q.topicId),
      sqlString(q.topicName),
      sqlString(q.moduleKey),
      sqlString(q.year),
      sqlString(q.region),
      sqlString(q.paperTitle),
      sqlString(q.qid),
      q.questionNo,
      sqlString(q.questionKind),
      sqlString(q.stem),
      sqlString(q.options),
      sqlString(q.answer),
      sqlString(q.explanation),
      q.materialId === null || q.materialId === undefined ? 'NULL' : q.materialId,
      sqlString(q.sourceFile),
      'NOW()',
      'NOW()'
    ].join(', ')})`).join(',\n')
    parts.push('INSERT INTO blog_xingce_special_question (id, topic_id, topic_name, module_key, year, region, paper_title, qid, question_no, question_kind, stem, options, answer, explanation, material_id, source_file, create_time, update_time) VALUES\n' + values + ';')
  }
  parts.push('COMMIT;')
  return parts.join('\n\n') + '\n'
}

function resolveDbConfig(env) {
  let host = env.DB_HOST || process.env.DB_HOST || 'localhost'
  let port = env.DB_PORT || process.env.DB_PORT || '3306'
  let dbName = env.DB_NAME || process.env.DB_NAME || 'ruoyi'
  if (env.DB_URL || process.env.DB_URL) {
    try {
      const url = new URL(env.DB_URL || process.env.DB_URL)
      host = url.hostname || host
      port = url.port || port
      dbName = url.pathname.replace(/^\//, '') || dbName
    } catch { /* 保留默认值 */ }
  }
  return {
    host,
    port,
    user: env.DB_USERNAME || env.DB_USER || process.env.DB_USERNAME || process.env.DB_USER || 'root',
    password: env.DB_PASSWORD ?? process.env.DB_PASSWORD ?? '123456',
    database: dbName
  }
}

function resolveMysqlBin(optionValue, env) {
  if (optionValue) return optionValue
  if (env.MYSQL_BIN || process.env.MYSQL_BIN) return env.MYSQL_BIN || process.env.MYSQL_BIN
  const localKnown = 'D:/Environment/mysql-5.7.44-winx64/bin/mysql.exe'
  return fs.existsSync(localKnown) ? localKnown : 'mysql'
}

function executeSql(sqlText, config, mysqlBin) {
  const args = [
    `--host=${config.host}`,
    `--port=${config.port}`,
    `--user=${config.user}`,
    '--default-character-set=utf8mb4',
    '--binary-mode=1',
    `--database=${config.database}`
  ]
  const result = spawnSync(mysqlBin, args, {
    input: sqlText,
    encoding: 'utf8',
    maxBuffer: 128 * 1024 * 1024,
    env: { ...process.env, MYSQL_PWD: config.password }
  })
  if (result.error) {
    throw new Error(`无法启动 MySQL 客户端 (${mysqlBin}): ${result.error.message}`)
  }
  if (result.status !== 0) {
    throw new Error(`MySQL 导入失败 (exit ${result.status}):\n${result.stderr || result.stdout}`)
  }
}

async function main() {
  const options = parseArgs(process.argv.slice(2))
  const fileEnv = loadEnvFile(path.join(PROJECT_ROOT, '.env'))
  const env = { ...fileEnv }
  const sourceRoot = path.resolve(options.source)

  if (!options.skipImages) {
    await uploadImages({ sourceRoot, env, options })
    if (options.imagesOnly) return
  } else if (options.imagesOnly) {
    console.log('[图片] 已跳过')
    return
  }

  if (options.skipDb) {
    console.log('[数据库] 已跳过')
    return
  }

  const data = parseSource(sourceRoot)
  validateParsed(data)
  const sqlText = buildImportSql(data)
  const outputPath = path.join(PROJECT_ROOT, 'target', 'xingce-special-import.sql')
  fs.mkdirSync(path.dirname(outputPath), { recursive: true })
  fs.writeFileSync(outputPath, sqlText, 'utf8')
  console.log(`[SQL] 已生成 ${outputPath} (${(Buffer.byteLength(sqlText) / 1024 / 1024).toFixed(2)} MB)`)

  if (options.dryRun) return
  const dbConfig = resolveDbConfig(fileEnv)
  const mysqlBin = resolveMysqlBin(options.mysqlBin, fileEnv)
  console.log(`[数据库] 写入 ${dbConfig.host}:${dbConfig.port}/${dbConfig.database}`)
  executeSql(sqlText, dbConfig, mysqlBin)
  console.log('[数据库] 导入完成')
}

main().catch(error => {
  console.error(`\n导入失败: ${error?.stack || error}`)
  process.exitCode = 1
})
