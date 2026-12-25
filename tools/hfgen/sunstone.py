"""The Sun Stone: the carving is the real one, from the photograph in Alexander, Latin-American Mythology (1920), Plate XIV, straightened and laid into a basalt disc pictured by FLUX 3 Image Klein.
Usage: sunstone.py <page 177 png> <blank disc png> <out webp>"""
import sys, cv2, numpy as np
g = cv2.cvtColor(cv2.imread(sys.argv[1]), cv2.COLOR_BGR2GRAY); B = cv2.imread(sys.argv[2])
E = ((523., 811.), (780., 850.), 0.)   # centre, axes, turn of the disc's carved rim: refined below
if len(sys.argv) > 4: E = eval(sys.argv[4])
(cx, cy), (w, h), a = E; N = 1400; k = N / 2
A = np.deg2rad(a); R = np.array([[np.cos(A), -np.sin(A)], [np.sin(A), np.cos(A)]]); M = R @ np.diag([w / 2, h / 2]) @ R.T / k
T = np.float32([[M[0, 0], M[0, 1], cx - (M[0, 0] + M[0, 1]) * k], [M[1, 0], M[1, 1], cy - (M[1, 0] + M[1, 1]) * k]])
f = cv2.warpAffine(g, T, (N, N), flags=cv2.INTER_CUBIC | cv2.WARP_INVERSE_MAP).astype(np.float32)
f = cv2.rotate(f, cv2.ROTATE_90_CLOCKWISE)   # the plate is printed on its side: the key puts 13 Acatl at the top and the serpents' heads at the foot
lo = cv2.GaussianBlur(f, (0, 0), 70); sd = np.sqrt(cv2.GaussianBlur((f - lo) ** 2, (0, 0), 70)) + 6; d = cv2.GaussianBlur((f - lo) / sd, (0, 0), 1.2); d = d + .7 * (d - cv2.GaussianBlur(d, (0, 0), 5)); d = np.clip(d, -2.6, 2.6)
X, Y, r = 768, 768, 662; s = 2 * r; d = cv2.resize(d, (s, s), interpolation=cv2.INTER_AREA); yy, xx = np.mgrid[:s, :s]; q = 1.0 * np.sqrt((xx - r) ** 2 + (yy - r) ** 2) / r; m = np.clip((.985 - q) / .02, 0, 1)
roi = B[Y - r:Y + r, X - r:X + r].astype(np.float32); gain = np.exp(np.where(d > 0, .30, .55) * d * m)[..., None]; warm = 1 + np.clip(d, 0, 3)[..., None] * m[..., None] * np.array([.0, .03, .06], np.float32)
o = roi * (1 + .55 * m[..., None]) * gain * warm + np.clip(d, 0, 3)[..., None] * m[..., None] * 4; O = B.copy(); O[Y - r:Y + r, X - r:X + r] = np.clip(o, 0, 255).astype(np.uint8); cv2.imwrite(sys.argv[3], O, [cv2.IMWRITE_WEBP_QUALITY, 92])
