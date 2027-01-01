import os, numpy as np
from PIL import Image
from scipy import ndimage
import onnxruntime as ort
S = ort.InferenceSession(os.environ.get("LAMA", "lama.onnx"), providers=["CPUExecutionProvider"])
def combler(orig, dest, trou):
    """Redessine les points de « trou » à partir de ce qui les entoure."""
    H, W = trou.shape; sortie = dest.copy(); groupes, k = ndimage.label(ndimage.binary_dilation(trou, iterations=8))
    for i, bo in enumerate(ndimage.find_objects(groupes), 1):
        cote = min(max(int(max(bo[0].stop - bo[0].start, bo[1].stop - bo[1].start) * 2) + 40, 192), W)
        y0 = int(np.clip((bo[0].start + bo[0].stop) // 2 - cote // 2, 0, H - cote)); x0 = int(np.clip((bo[1].start + bo[1].stop) // 2 - cote // 2, 0, W - cote))
        z = (slice(y0, y0 + cote), slice(x0, x0 + cote)); m = (trou & (groupes == i))[z]
        if not m.any(): continue
        a = np.array(Image.fromarray(orig[z]).resize((512, 512), Image.LANCZOS)).astype(np.float32).transpose(2, 0, 1)[None] / 255
        mk = np.array(Image.fromarray((trou[z] * 255).astype(np.uint8)).resize((512, 512))) > 20
        r = S.run(None, {S.get_inputs()[0].name: a, S.get_inputs()[1].name: mk.astype(np.float32)[None, None]})[0][0].transpose(1, 2, 0)
        r = np.clip(r if r.max() > 2 else r * 255, 0, 255).astype(np.uint8)
        sortie[z][m] = np.array(Image.fromarray(r).resize((cote, cote), Image.LANCZOS))[m]
    return sortie
