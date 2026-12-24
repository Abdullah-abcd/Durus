"""Is the scholar filmed? V = he moves, P = still photo of him, F = film without him, T = fixed background or text.

Rule measured in docs/refonte/FAITS-contenu.md section 1: three stills taken by YouTube along the video + YuNet faces."""
import threading
from pathlib import Path

import requests

MODEL = Path(__file__).parent.parent / "models" / "face_detection_yunet_2023mar.onnx"
FACE_SCORE = 0.6
FACE_AREA = 0.008      # share of the picture
FACE_ALONE = 0.012     # a face this big in one picture is enough when the film changes everywhere (credits, crowd of the Haram)
FACE_SMALL = 0.003     # a man seen from afar, if there are few faces: more is a crowd
FEW_FACES = 3
FILM = 15              # smallest difference between the pictures of a film that changes everywhere
FACE_MOVES = 15        # mean difference inside the face box, on 255
STILL = 2.0            # mean difference of two pictures that are the same
_local = threading.local()


class Refused(Exception):
    pass


def decide(areas, face_change, differences, faces=0):
    """areas: biggest face of each of the 3 pictures; face_change: biggest change in a face box; differences: picture to picture;
    faces: most faces of at least FACE_SMALL in one picture."""
    seen = sum(a >= FACE_AREA for a in areas)
    if seen >= 2:
        return "V" if face_change >= FACE_MOVES else "P"
    if max(areas) >= FACE_ALONE and min(differences) >= FILM:
        return "V"
    if sum(a >= FACE_SMALL for a in areas) >= 2 and faces <= FEW_FACES and face_change >= FACE_MOVES and min(differences) >= STILL:
        return "V"
    return "T" if min(differences) < STILL else "F"


def _session():
    if not hasattr(_local, "http"):
        _local.http = requests.Session()
    return _local.http


def _faces(image):
    import cv2
    if not hasattr(_local, "net"):
        _local.net = cv2.FaceDetectorYN.create(str(MODEL), "", (480, 360), FACE_SCORE, 0.3, 50)
    h, w = image.shape[:2]
    _local.net.setInputSize((w, h))
    _, found = _local.net.detect(image)
    if found is None:
        return []
    return [(float(f[2] * f[3] / (w * h)), [float(x) for x in f[:4]]) for f in found if float(f[-1]) >= FACE_SCORE]


def _download(video):
    import cv2
    import numpy as np
    for pattern in ("hq{}.jpg", "{}.jpg"):
        pictures = []
        for k in (1, 2, 3):
            r = _session().get(f"https://i.ytimg.com/vi/{video}/" + pattern.format(k), timeout=20)
            if r.status_code in (403, 429):
                raise Refused(f"i.ytimg.com {r.status_code}")
            if r.status_code != 200:
                break
            image = cv2.imdecode(np.frombuffer(r.content, np.uint8), cv2.IMREAD_COLOR)
            if image is None:
                break
            pictures.append(image if image.shape[:2] == (360, 480) else cv2.resize(image, (480, 360)))
        if len(pictures) == 3:
            return pictures
    return None


def measure(pictures):
    import cv2
    import numpy as np
    gray = [cv2.cvtColor(p, cv2.COLOR_BGR2GRAY) for p in pictures]
    soft = [cv2.GaussianBlur(g[45:315], (5, 5), 0).astype(np.int16) for g in gray]     # without the black bands
    faces = [_faces(p) for p in pictures]
    pairs = ((0, 1), (1, 2), (0, 2))
    differences = [float(np.abs(soft[a] - soft[b]).mean()) for a, b in pairs]
    change = 0.0
    for a, b in pairs:
        if not faces[a]:
            continue
        x, y, w, h = (int(max(0, v)) for v in max(faces[a], key=lambda f: f[0])[1])
        zone = np.abs(gray[a].astype(np.int16) - gray[b].astype(np.int16))[y:y + h, x:x + w]
        if zone.size:
            change = max(change, float(zone.mean()))
    return [max((f[0] for f in one), default=0.0) for one in faces], change, differences, max(sum(f[0] >= FACE_SMALL for f in one) for one in faces)


def classify(video):
    """'V', 'P', 'F', 'T', or None when the three pictures do not exist (yet)."""
    pictures = _download(video)
    return decide(*measure(pictures)) if pictures else None
