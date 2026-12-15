"""Adiciona ao modelo Piper 1.5 a junção de ditongos (vowel_clusters) que o
sherpa-onnx 1.13.8 não faz: troca 'a _ ɪ' por 'aɪ' (e os outros pares do
config) antes da rede, e ajusta input_lengths. Uso: entrada.onnx config.json saida.onnx"""
import sys, json, onnx
from onnx import helper as h, TensorProto as T
src, cfgp, dst = sys.argv[1:4]
cfg = json.load(open(cfgp, encoding="utf-8")); idm = cfg["phoneme_id_map"]
pad = idm["_"][0]
if not cfg.get("vowel_clusters"):
    sys.exit("o config não tem vowel_clusters: o modelo não precisa desta conversão")
pares = [(idm[a][0], idm[b][0], idm[a + b][0]) for a, b in cfg["vowel_clusters"]]
m = onnx.load(src); g = m.graph
if max(o.version for o in m.opset_import if o.domain in ("", "ai.onnx")) < 13:
    sys.exit("precisa de opset 13 ou maior")
segundos = {b for _, b, _ in pares}
if any(a in segundos for a, _, _ in pares):
    sys.exit("pares encadeados não suportados")
for n in g.node:
    n.input[:] = [{"input": "vc_in", "input_lengths": "vc_len"}.get(i, i) for i in n.input]
def c(nome, val, tipo=T.INT64, dims=()):
    g.initializer.append(h.make_tensor(nome, tipo, dims, val if isinstance(val, list) else [val])); return nome
nos = []
def no(op, ins, outs, **kw): nos.append(h.make_node(op, ins, outs, **kw)); return outs[0]
c("vc_ax0", [0], dims=[1]); c("vc_um", [1], dims=[1]); c("vc_dois", [2], dims=[1]); c("vc_fim", [2**62], dims=[1])
c("vc_menos1", -1); c("vc_zero_pad", pad); c("vc_pad1", [0, 1], dims=[2]); c("vc_pad2", [0, 2], dims=[2])
c("vc_padL1", [1, 0], dims=[2]); c("vc_padL2", [2, 0], dims=[2])
v = no("Squeeze", ["input", "vc_ax0"], ["vc_v"])
v1 = no("Pad", [no("Slice", [v, "vc_um", "vc_fim"], ["vc_s1"]), "vc_pad1", "vc_menos1"], ["vc_v1"])
v2 = no("Pad", [no("Slice", [v, "vc_dois", "vc_fim"], ["vc_s2"]), "vc_pad2", "vc_menos1"], ["vc_v2"])
meio = no("Equal", [v1, "vc_zero_pad"], ["vc_meio"])
atual, inicio = v, None
for k, (a, b, cl) in enumerate(pares):
    ea = no("Equal", [v, c(f"vc_ca{k}", a)], [f"vc_ea{k}"]); eb = no("Equal", [v2, c(f"vc_cb{k}", b)], [f"vc_eb{k}"])
    s = no("And", [no("And", [ea, meio], [f"vc_x{k}"]), eb], [f"vc_st{k}"])
    atual = no("Where", [s, c(f"vc_cc{k}", cl), atual], [f"vc_w{k}"])
    inicio = s if inicio is None else no("Or", [inicio, s], [f"vc_or{k}"])
ini_i = no("Cast", [inicio], ["vc_ini"], to=T.INT64)
d1 = no("Slice", [no("Pad", [ini_i, "vc_padL1"], ["vc_p1"]), c("vc_z0", [0], dims=[1]), no("Shape", [v], ["vc_sh"])], ["vc_d1"])
d2 = no("Slice", [no("Pad", [ini_i, "vc_padL2"], ["vc_p2"]), "vc_z0", "vc_sh"], ["vc_d2"])
manter = no("Equal", [no("Add", [d1, d2], ["vc_d"]), c("vc_zero", 0)], ["vc_keep"])
saida = no("Compress", [atual, manter], ["vc_c"], axis=0)
no("Unsqueeze", [saida, "vc_ax0"], ["vc_in"])
no("Reshape", [no("Size", [saida], ["vc_n"]), "vc_um"], ["vc_len"])
antigos = list(g.node); del g.node[:]; g.node.extend(nos + antigos)
onnx.checker.check_model(m); onnx.save(m, dst); print("ok", pares)
