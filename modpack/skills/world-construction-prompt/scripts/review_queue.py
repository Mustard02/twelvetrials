"""Make a triage list from read-only probes. A quiet queue is not a beauty verdict.
Checks refer to existing JSON reports outside a live world. See references/erosion/checks.md.
"""
import argparse
import json
from pathlib import Path
from math import isfinite


def read(p):
    return json.loads(p.read_text('utf-8-sig'))


def inspect(rule, data):
    """Yield review priority, reason, local evidence, next action. Intent remains project-specific."""
    kind = rule['kind']
    for step in rule.get('path', []):
        data = data[step]
    if kind == 'state':
        if not data['ok']:
            yield 0, '状态、计划刻或环境异常', data, '回到受保护的原件核对，不把试验副本写回。'
    elif kind == 'joint':
        if not data['pairs']:
            raise ValueError('No joint pairs')
        for p in data['pairs']:
            if p['status'] in ('gap', 'empty'):
                yield 0, '预定直连接缝有空隙', p, '先改接触面、承托或构件进深。再从斜下方检查。'
            elif p['status'] == 'unknown' or p.get('overlap_axes', 2) < 2:
                yield 1, '模型包围范围不足以证实面接触', p, '检查侧面和背面。细杆可能只沿线相交。'
    elif kind == 'sight':
        query = data[rule['view']]
        counts = query['counts']
        low = rule.get('min_clear', 0)
        high = rule.get('max_clear', len(query['rays']))
        if not 0 <= low <= high <= len(query['rays']):
            raise ValueError('Check min_clear/max_clear')
        if counts['missing']:
            yield 0, '目标缺失或定位改变', query['eye'], '重测目标格，定位错了不能拿来判遮挡。'
        elif counts['clear']+counts['uncertain'] < low or counts['clear'] > high:
            yield 1, '与此处需要的遮挡程度相反', dict(eye=query['eye'], counts=counts,
                witnesses=[r['witness'] for r in query['rays'] if r.get('witness')][:4]), '调整开口或前后位置，再看前一步和后一步。'
        elif counts['uncertain']:
            yield 1, '有未判定的射线', counts, '用玩家视角确认玻璃、栏杆、树叶和半砖的实遮挡。'
    elif kind == 'plan':
        q = data[rule['probe']]
        intent = rule.get('intent', q.get('intent', 'review'))
        if not q['nonempty']:
            yield 1, '采样全空', rule['probe'], '先核对方向、范围与方块标签。'
        elif intent == 'preserve':
            if q['unique_nonempty'] != 1 or q['empty']:
                yield 2, '预期一致的模数分叉', q['counts'], '核对受力轴、端跨与用户要求，保留有依据的变化。'
        elif intent in ('review', 'vary'):
            if q['same']:
                yield 2, '局部格位完全重复', [r[:5] for r in q['same'][:4]], '先查用途，必要时改动线、体量或采光。'
            if 'near_at' in rule:
                if not 0 < rule['near_at'] <= 1:
                    raise ValueError('near_at must be in (0,1]')
                near = [p for p in q['near'] if p['iou'] >= rule['near_at']]
                if near:
                    yield 2, '达到本次指定的近似度', near, '挑最相似的一对侧看，确定相似部分是否有理由保留。'
        else:
            raise ValueError('Use preserve, review or vary')
    elif kind == 'light':
        sample = data[rule['image']]['measurements']
        first, other = rule['brighter'], rule['darker']
        delta = sample[first]['median'] - sample[other]['median']
        if delta <= rule.get('above', 0):
            yield 1, '约定的明暗顺序或余量未达成', dict(delta=delta, zones=[first, other]), '核对同机位和区域，再改本色、遮挡或灯位。'
    elif kind == 'style':
        hits = {k:r['examples'][:2] for k,r in data['results'].items() if r['paired_cells']}
        if len(hits) > 1:
            yield 2, '不同项目出现同一贴面搭配', hits, '抽看坐标，分清窗、护栏和装饰。形式相同且没有功能理由时再换解。'
    elif kind == 'walk':
        if not data:
            raise ValueError('No traversal results')
        for name, sample in data.items():
            if (not isinstance(sample, list) or len(sample) < 6 or not isinstance(sample[0], str)
                    or any(type(x) not in (int, float) or not isfinite(x) for x in sample[1:5])
                    or sample[4] < 0 or type(sample[5]) is not int or sample[5] not in (0, 1)):
                raise ValueError('Expected [state,x,y,z,distance,on_ground] at '+str(name))
        failed = [k for k, v in data.items() if v[0] != 'reached' or
                  ('max_error' in rule and v[4] > rule['max_error']) or
                  (rule.get('grounded') and v[5] != 1)]
        if failed:
            yield 0, '指定路线有卡点', {k:data[k] for k in failed}, '检查实测终点、下一个踏步、低梁和侧栏，修后重新走。'
    else:
        raise ValueError('Unknown check '+kind)


def coverage(rule, data):
    """Report enough of the sampled scope to catch common cases of accidentally deleted checks."""
    for step in rule.get('path', []):
        data = data[step]
    kind = rule['kind']
    if kind == 'walk':
        return sorted(data)
    if kind == 'joint':
        return sorted([p['id'], p['a'], p['b']] for p in data['pairs'])
    if kind == 'state':
        return [data.get('anchors'), data.get('radius'), data.get('cells')]
    if kind == 'light':
        return data[rule['image']]['rectangles']
    if kind == 'style':
        return [data['base'], data['overlay'], sorted(data['results'])]
    if kind == 'plan':
        return sorted(data[rule['probe']]['counts'])
    if kind == 'sight':
        return [row['target'] for row in data[rule['view']]['rays']]
    raise ValueError('Unknown check '+kind)


def triage(spec, root):
    issues, tests, reports = [], {}, {}
    for rule in spec['checks']:
        k = rule['id']
        if k in tests:
            raise ValueError('Duplicate check id '+k)
        origin = root / rule['file']
        if origin not in reports:
            reports[origin] = read(origin)
        tests[k] = {'test': {n:v for n,v in rule.items() if n != 'file'}, 'file': rule['file'], 'flags': 0}
        if rule['kind'] == 'plan' and 'intent' not in rule:
            section = reports[origin]
            for name in rule.get('path', []):
                section = section[name]
            tests[k]['test']['intent'] = section[rule['probe']].get('intent', 'review')
        tests[k]['coverage'] = coverage(rule, reports[origin])
        for severity, cause, witness, action in inspect(rule, reports[origin]):
            item = dict(priority=severity, id=k, reason=cause, witness=witness, action=action)
            tests[k]['flags'] += 1
            issues.append(item)
    if not tests:
        raise ValueError('Supply at least one check')
    issues.sort(key=lambda a:a['priority'])
    return {'scope': '下列仅为检查范围内的返工线索。仍须比较实际画面与用途。', 'checks':tests,
            'queue':issues, 'first':issues[0]['id'] if issues else None}


def compare(now, old):
    outcome = {}
    for k in sorted(set(now['checks']) | set(old['checks'])):
        a, b = old['checks'].get(k), now['checks'].get(k)
        if not a or not b:
            outcome[k] = 'new_test' if not a else 'not_retested'
        elif a['test'] != b['test']:
            outcome[k] = 'criteria_changed'
        elif a.get('coverage') != b.get('coverage'):
            outcome[k] = 'coverage_changed'
        elif a['flags'] and not b['flags']:
            outcome[k] = 'not_flagged_this_time'
        elif not a['flags'] and b['flags']:
            outcome[k] = 'new_flag'
        else:
            outcome[k] = 'still_flagged' if b['flags'] else 'no_flag'
    return outcome


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('plan', type=Path)
    ap.add_argument('--previous', type=Path)
    ap.add_argument('-o','--out',type=Path)
    a = ap.parse_args()
    spec = read(a.plan)
    inputs = [a.plan, a.previous, *(a.plan.parent / item['file'] for item in spec['checks'])]
    if a.out and (a.out.suffix.lower() != '.json' or any(f and a.out.resolve()==f.resolve() for f in inputs)):
        ap.error('Supply a separate .json report')
    ans = triage(spec, a.plan.parent)
    if a.previous:
        ans['comparison'] = compare(ans, read(a.previous))
    text = json.dumps(ans, indent=1, ensure_ascii=False)+'\n'
    if a.out:
        a.out.write_text(text, encoding='utf8')
    else:
        print(text)


if __name__=='__main__':
    main()

