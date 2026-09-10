#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把 gongkao-workbench-prototype.html 拆成 10 个自包含单视图页面（每页裁剪 CSS），生成到 mudao_pages/。"""
import re, os

SRC = os.path.join(os.path.dirname(__file__), 'gongkao-workbench-prototype.html')
OUT = os.path.join(os.path.dirname(__file__), 'mudao_pages')
os.makedirs(OUT, exist_ok=True)

src = open(SRC, encoding='utf-8').read()

def grab(pattern):
    m = re.search(pattern, src, re.S)
    if not m:
        raise RuntimeError('pattern not found: ' + pattern[:60])
    return m.group(0)

def grab1(pattern):
    m = re.search(pattern, src, re.S)
    if not m:
        raise RuntimeError('pattern not found: ' + pattern[:60])
    return m.group(1)

def extract_div(pattern):
    m = re.search(pattern, src, re.S)
    if not m:
        raise RuntimeError('div not found: ' + pattern[:60])
    start = m.start(); depth = 0
    for sm in re.finditer(r'<(/?)div\b[^>]*>', src[start:], re.I):
        if sm.group(1) == '/':
            depth -= 1
            if depth == 0:
                return src[start:start + sm.end()]
        else:
            depth += 1
    raise RuntimeError('unbalanced div: ' + pattern[:60])

banner   = '<div class="proto-banner">🔍 原型示意 · 仅用于确认布局与交互 · 非最终实现 · 数据均为示例</div>'
header   = grab1(r'<header class="navbar">(.*?)</header>')
home_sec = grab1(r'<section id="view-home"[^>]*>(.*?)</section>')
tab_sec  = extract_div(r'<div class="tab-row">')
gk_head  = extract_div(r'<div class="gk-head">')
subnav_xingce  = extract_div(r'<div class="subnav glass" id="subnav-xingce"[^>]*>')
subnav_shenlun = extract_div(r'<div class="subnav glass" id="subnav-shenlun"[^>]*>')

# ---------- CSS: 裁剪 ----------
css_raw = re.search(r'<style>(.*?)</style>', src, re.S).group(1)
css_raw = re.sub(r'/\*.*?\*/', '', css_raw, flags=re.S)
css_raw = re.sub(r'\s+', ' ', css_raw).replace('; }', '}').replace(' }', '}').replace(': ', ':')

def split_blocks(css):
    blocks = []; depth = 0; cur = ''
    for ch in css:
        cur += ch
        if ch == '{': depth += 1
        elif ch == '}':
            depth -= 1
            if depth == 0: blocks.append(cur); cur = ''
    if cur.strip(): blocks.append(cur)
    return blocks

BLOCKS = split_blocks(css_raw)

SHARED = {
    ':root','*',
    'body','.proto-banner','.navbar','.nav-left','.logo-icon','.logo-text','.nav-center',
    '.nav-item','.nav-item:hover','.nav-item.active','.nav-item .chip','.nav-right',
    '.page','.glass','.hero-title','.hero-sub','.muted',
    '.gk-head','.tab-row','.tab','.tab.active','.gk-body','.subnav','.subnav-item',
    '.subnav-item:hover','.subnav-item.active','.subnav-item .i',
    '.pane','.pane-title','.pane-sub','.toolbar','.btn','.btn:hover','.btn.ghost','.btn.small',
    'table.tbl','.tbl th','.tbl td','.tbl tr:hover td',
    '.tag','.tag.blue','.tag.coral','.tag.lav','.tag.gray',
    '.chips','.chip-btn','.chip-btn.active','@media (max-width:900px)','@keyframes fadeIn',
}
VARIANT = {
    'home': {'@keyframes fadeIn','.home-head','.cards','.dir-card','.dir-card:hover:not(.locked)',
             '.dir-card.locked','.dir-icon','.dir-title','.dir-desc','.dir-cta','.dir-tag',
             '.dir-tag.locked','.dir-card.blue','.dir-card.pink','.dir-card.lav'},
    'x-practice': {'.q-card','.q-material','.q-stem','.option','.option:hover','.option.sel',
                   '.option .k','.q-footer','.q-progress','.analysis','.analysis.show',
                   '.analysis b.correct','.analysis b.wrong'},
    'x-stat': {'.stat-grid','.stat-box','.stat-num','.stat-num.grad','.stat-label','.donut',
               '.donut::after','.bar-row','.bar-label','.bar-track','.bar-fill','.bar-val'},
    's-material': {'.mat-grid','.mat-card','.mat-card:hover','.mat-title','.mat-text','.mat-meta'},
    's-writing': {'.editor','.editor[contenteditable]:focus','.word-count'},
    's-reading': {'.jump-card','.jump-card:hover','.jump-icon','.jump-body','.jump-title',
                  '.jump-sub','.jump-arrow'},
}

def pick_css(vkey):
    allowed = SHARED | VARIANT.get(vkey, set())
    out = []
    for b in BLOCKS:
        sel_part = b[:b.index('{')]
        selectors = [s.strip() for s in sel_part.split(',')]
        if any(s in allowed for s in selectors):
            out.append(b)
    return ''.join(out)

def activate_tab(tab_row, area):
    x_c = 'active' if area == 'xingce' else ''
    s_c = 'active' if area == 'shenlun' else ''
    tab_row = re.sub(r'<div class="tab( active)?"[^>]*id="tab-xingce"', f'<div class="tab {x_c.strip()}" id="tab-xingce"', tab_row, flags=re.S)
    tab_row = re.sub(r'<div class="tab( active)?"[^>]*id="tab-shenlun"', f'<div class="tab {s_c.strip()}" id="tab-shenlun"', tab_row, flags=re.S)
    return tab_row

def activate_side(side, target):
    side = re.sub(r'class="subnav-item active"', 'class="subnav-item"', side)
    side = re.sub(r'class="subnav-item" data-pane="' + target + '"',
                  'class="subnav-item active" data-pane="' + target + '"', side)
    return side

def build_page(title, body, vkey):
    return (f'<!DOCTYPE html>\n<html lang="zh-CN">\n<head>\n<meta charset="UTF-8">\n'
            f'<meta name="viewport" content="width=device-width, initial-scale=1.0">\n'
            f'<title>{title}</title>\n<style>{pick_css(vkey)}</style>\n</head>\n<body>\n'
            f'{banner}\n<header class="navbar">\n{header.strip()}\n</header>\n<main>\n{body}\n</main>\n</body>\n</html>')

def leaf_body(target, area):
    pane  = extract_div(r'<div class="pane glass" id="pane-' + target + r'"[^>]*>')
    pane  = re.sub(r'\s+hidden', '', pane, count=1)
    side  = subnav_xingce if area == 'xingce' else subnav_shenlun
    side  = re.sub(r'\s+hidden', '', side, count=1)
    side  = activate_side(side, target)
    tab   = activate_tab(tab_sec, area)
    return ('  <section class="page">\n'
            f'    {gk_head.strip()}\n    {tab.strip()}\n'
            '    <div class="gk-body">\n'
            f'      {side.strip()}\n'
            '      <div class="content" id="content">\n'
            f'        {pane.strip()}\n'
            '      </div>\n    </div>\n  </section>')

pages = [
    ('home',          '首页（工作台三卡片）'),
    ('x-bank',        '行测·题库管理'),
    ('x-practice',    '行测·按模块刷题'),
    ('x-paper',       '行测·套卷模拟'),
    ('x-wrong',       '行测·错题本'),
    ('x-stat',        '行测·学习统计'),
    ('s-material',    '申论·素材库'),
    ('s-writing',     '申论·写作练习'),
    ('s-article',     '申论·文章管理'),
    ('s-reading',     '申论·时评阅读'),
]
AREA = dict(map(lambda k: (k, 'xingce'),
    ['x-bank','x-practice','x-paper','x-wrong','x-stat']))
for k in ['s-material','s-writing','s-article','s-reading']: AREA[k] = 'shenlun'

for i, (key, title) in enumerate(pages):
    if key == 'home':
        body = '  <section class="page">\n' + home_sec.strip() + '\n  </section>'
        html = build_page(title, body, 'home')
    else:
        html = build_page(title, leaf_body(key, AREA[key]), key)
    fn = os.path.join(OUT, f'{i+1:02d}_{key}.html')
    open(fn, 'w', encoding='utf-8').write(html)
    print(f'{fn}  ({len(html)} bytes)')