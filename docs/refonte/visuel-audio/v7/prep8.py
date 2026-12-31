# la ruelle garde son ciel dessiné (masque de ciel vide)
from PIL import Image
import numpy as np, base64, io
b=io.BytesIO(); Image.fromarray(np.zeros((1672,941,3),np.uint8)).save(b,'PNG',optimize=True)
open('/home/user/visuel-audio/v7/images3.js','w').write('IMG.portes_ciel="data:image/png;base64,%s";\n'%base64.b64encode(b.getvalue()).decode())
