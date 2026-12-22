// Small offline ray tracer for authored station parts: Minecraft style boxes, block light, soft occlusion. Input is written by lobby_preview.py.
// Usage: trace scene.bin out.ppm w h px py pz yaw pitch fov [ortho-half-height clip-y]
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
typedef struct { int w, h; unsigned char *p; } Tex;
typedef struct { float f[3], t[3]; int tex[6]; float uv[6][4]; int axis; float ang, org[3]; } Box;
typedef struct { int first, n, yrot, solid, light; } State;
typedef struct { float inv[12], fwd[12], lo[3], hi[3]; int first, n, bright; } Inst;
typedef struct { float inv[12], w, h; int tex; float c[3], r; } Quad;
typedef struct { float a[3], b[3], c[3], col[4]; } Tri;
static Tex *tex; static Box *box; static State *st; static Inst *inst; static Quad *quad; static Tri *tri; static int *cell; static float *lightv;
static int nt, nb, ns, ni, nq, ng, O[3], S[3]; static float triLo[3], triHi[3];
static int W, H; static float P[3], yaw, pit, fov, ortho, clipy; static unsigned char *img;
static void rd(void *p, size_t s, size_t n, FILE *f) { if (fread(p, s, n, f) != n) { fprintf(stderr, "short scene\n"); exit(1); } }
static int at(int x, int y, int z) { x -= O[0]; y -= O[1]; z -= O[2]; if (x < 0 || y < 0 || z < 0 || x >= S[0] || y >= S[1] || z >= S[2]) return -1; return cell[(y * S[2] + z) * S[0] + x]; }
static float lit(int x, int y, int z) { x -= O[0]; y -= O[1]; z -= O[2]; if (x < 0 || y < 0 || z < 0 || x >= S[0] || y >= S[1] || z >= S[2]) return 0; return lightv[(y * S[2] + z) * S[0] + x]; }
static void xf(const float *m, const float *p, float w, float *o) { for (int i = 0; i < 3; i++) o[i] = m[i * 4] * p[0] + m[i * 4 + 1] * p[1] + m[i * 4 + 2] * p[2] + m[i * 4 + 3] * w; }
static int slab(const float *o, const float *d, const float *lo, const float *hi, float *tn, float *tf, int *ax) {
    float a = -1e9f, b = 1e9f; int k = -1;
    for (int i = 0; i < 3; i++) { if (fabsf(d[i]) < 1e-9f) { if (o[i] < lo[i] || o[i] > hi[i]) return 0; continue; }
        float p = (lo[i] - o[i]) / d[i], q = (hi[i] - o[i]) / d[i]; if (p > q) { float t = p; p = q; q = t; } if (p > a) { a = p; k = i; } if (q < b) b = q; if (a > b) return 0; }
    *tn = a; *tf = b; *ax = k; return b > 0;
}
static void rotv(int ax, float s, float c, const float *in, float *o) { int u = (ax + 1) % 3, v = (ax + 2) % 3; o[ax] = in[ax]; o[u] = c * in[u] - s * in[v]; o[v] = s * in[u] + c * in[v]; }
// nearest textured hit of a box list in model units; returns 1 and fills colour, normal (model space)
static int boxes(int first, int n, const float *o0, const float *d0, float tmin, float *best, float *col, float *nrm) {
    int got = 0;
    for (int i = first; i < first + n; i++) {
        Box *b = &box[i]; float o[3], d[3]; memcpy(o, o0, 12); memcpy(d, d0, 12); float s = 0, c = 1;
        if (b->axis >= 0) { float a = -b->ang * M_PI / 180; s = sinf(a); c = cosf(a); float q[3] = {o0[0] - b->org[0], o0[1] - b->org[1], o0[2] - b->org[2]}; rotv(b->axis, s, c, q, o); rotv(b->axis, s, c, d0, d); for (int k = 0; k < 3; k++) o[k] += b->org[k]; }
        float tn, tf; int ax; if (!slab(o, d, b->f, b->t, &tn, &tf, &ax) || ax < 0) continue;
        if (tn < tmin || tn >= *best) continue;
        int face = ax == 1 ? (d[1] > 0 ? 0 : 1) : ax == 2 ? (d[2] > 0 ? 2 : 3) : (d[0] > 0 ? 4 : 5);
        if (b->tex[face] < 0) continue;
        float h[3], q[3]; for (int k = 0; k < 3; k++) { h[k] = o[k] + d[k] * tn; float e = b->t[k] - b->f[k]; q[k] = e > 1e-6f ? (h[k] - b->f[k]) / e : 0; }
        float u, v; switch (face) { case 0: u = q[0]; v = 1 - q[2]; break; case 1: u = q[0]; v = q[2]; break; case 2: u = 1 - q[0]; v = 1 - q[1]; break; case 3: u = q[0]; v = 1 - q[1]; break; case 4: u = q[2]; v = 1 - q[1]; break; default: u = 1 - q[2]; v = 1 - q[1]; }
        float *U = b->uv[face]; u = (U[0] + (U[2] - U[0]) * u) / 16; v = (U[1] + (U[3] - U[1]) * v) / 16;
        Tex *T = &tex[b->tex[face]]; int tx = (int) (u * T->w), ty = (int) (v * T->h); if (tx < 0) tx = 0; if (ty < 0) ty = 0; if (tx >= T->w) tx = T->w - 1; if (ty >= T->h) ty = T->h - 1;
        unsigned char *p = T->p + (ty * T->w + tx) * 4; if (p[3] < 8) continue;
        *best = tn; got = 1; for (int k = 0; k < 4; k++) col[k] = p[k] / 255.f;
        float m[3] = {0, 0, 0}; m[ax] = d[ax] > 0 ? -1 : 1; if (b->axis >= 0) rotv(b->axis, -s, c, m, nrm); else memcpy(nrm, m, 12);
    }
    return got;
}
// vanilla lightmap at the default brightness setting, ambient light 0.06
static float curve(float l) { l /= 15; l = .06f + .94f * l / (4 - 3 * l); float g = 1 - (1 - l) * (1 - l) * (1 - l) * (1 - l); return (l + (g - l) * .5f) * .96f + .03f; }
static float shadeAt(const float *p, const float *n) { // trilinear light just off the surface; opaque cells darken, which gives corner occlusion
    float q[3]; for (int k = 0; k < 3; k++) q[k] = p[k] + n[k] * .5f - .5f;
    int b[3]; float f[3]; for (int k = 0; k < 3; k++) { b[k] = (int) floorf(q[k]); f[k] = q[k] - b[k]; }
    float sum = 0, occ = 0, ws = 0;
    for (int i = 0; i < 8; i++) { int x = b[0] + (i & 1), y = b[1] + (i >> 1 & 1), z = b[2] + (i >> 2 & 1); float w = (i & 1 ? f[0] : 1 - f[0]) * (i & 2 ? f[1] : 1 - f[1]) * (i & 4 ? f[2] : 1 - f[2]);
        int c = at(x, y, z); if (c >= 0 && st[c].solid && !st[c].light) { occ += w; continue; } sum += w * lit(x, y, z); ws += w; }
    float l = ws > .01f ? sum / ws : 0; return curve(l) * (1 - .55f * occ);
}
static float dirs(const float *n) { return n[1] > .7f ? 1 : n[1] < -.7f ? .55f : fabsf(n[2]) > fabsf(n[0]) ? .82f : .66f; }
static void sky(const float *d, float *c) {
    float v = d[1] * .5f + .5f; c[0] = .02f + .03f * v; c[1] = .025f + .035f * v; c[2] = .06f + .08f * v;
    unsigned h = (unsigned) ((int) floorf(d[0] * 190) * 73856093 ^ (int) floorf(d[1] * 190) * 19349663 ^ (int) floorf(d[2] * 190) * 83492791); h ^= h >> 13; h *= 0x5bd1e995; h ^= h >> 15; if (h % 900 == 0) c[0] = c[1] = c[2] = .8f;
    float pd = d[0] * .35f + d[1] * -.02f + d[2] * .936f; if (pd > .962f) { float b = sinf(d[1] * 60) * .06f; c[0] = .86f + b; c[1] = .66f + b; c[2] = .5f + b; }
}
static void trace(const float *o, const float *d, float *out) {
    float acc[3] = {0, 0, 0}, tr = 1, tmin = 1e-4f;
    for (int layer = 0; layer < 14 && tr > .02f; layer++) {
        float best = 1e9f, col[4] = {0, 0, 0, 0}, n[3] = {0, 1, 0}; int bright = 0, hit = 0, lum = 0;
        for (int i = 0; i < ni; i++) { Inst *I = &inst[i]; float a, b; int ax; if (!slab(o, d, I->lo, I->hi, &a, &b, &ax) || a > best) continue;
            float lo[3], ld[3]; xf(I->inv, o, 1, lo); xf(I->inv, d, 0, ld); float m[3];
            if (boxes(I->first, I->n, lo, ld, tmin, &best, col, m)) { hit = 1; bright = I->bright; float t[3]; xf(I->fwd, m, 0, t); float L = sqrtf(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]); for (int k = 0; k < 3; k++) n[k] = t[k] / L; } }
        for (int i = 0; i < nq; i++) { Quad *q = &quad[i]; float lo[3], ld[3]; xf(q->inv, o, 1, lo); xf(q->inv, d, 0, ld); if (fabsf(ld[2]) < 1e-9f) continue; float t = -lo[2] / ld[2]; if (t < tmin || t >= best) continue;
            float u = lo[0] + ld[0] * t, v = lo[1] + ld[1] * t; if (u < 0 || v < 0 || u >= q->w || v >= q->h) continue; Tex *T = &tex[q->tex]; unsigned char *p = T->p + ((int) (v / q->h * T->h) * T->w + (int) (u / q->w * T->w)) * 4; if (p[3] < 8) continue;
            best = t; hit = 1; bright = 1; lum = 1; for (int k = 0; k < 4; k++) col[k] = p[k] / 255.f; }
        // voxel walk
        int c[3], sg[3]; float tm[3], td[3], t = tmin; for (int k = 0; k < 3; k++) { float p = o[k] + d[k] * t; c[k] = (int) floorf(p); sg[k] = d[k] > 0 ? 1 : -1; td[k] = fabsf(d[k]) < 1e-9f ? 1e9f : fabsf(1 / d[k]); tm[k] = fabsf(d[k]) < 1e-9f ? 1e9f : ((c[k] + (d[k] > 0)) - o[k]) / d[k]; }
        for (int s = 0; s < 400 && t < best; s++) {
            int id = at(c[0], c[1], c[2]);
            if (id >= 0 && st[id].n) { State *z = &st[id]; float lo[3] = {(o[0] - c[0]) * 16 - 8, (o[1] - c[1]) * 16, (o[2] - c[2]) * 16 - 8}, ld[3] = {d[0] * 16, d[1] * 16, d[2] * 16}, a = z->yrot * M_PI / 180, C = roundf(cosf(a)), Z = roundf(sinf(a));
                // block states turn clockwise seen from above; go back the other way
                float ro[3] = {C * lo[0] + Z * lo[2] + 8, lo[1], -Z * lo[0] + C * lo[2] + 8}, rdv[3] = {C * ld[0] + Z * ld[2], ld[1], -Z * ld[0] + C * ld[2]}, m[3];
                if (boxes(z->first, z->n, ro, rdv, tmin, &best, col, m)) { hit = 1; lum = 0; bright = z->light >= 10; n[0] = C * m[0] - Z * m[2]; n[1] = m[1]; n[2] = Z * m[0] + C * m[2]; } }
            int k = tm[0] < tm[1] ? (tm[0] < tm[2] ? 0 : 2) : (tm[1] < tm[2] ? 1 : 2); t = tm[k]; tm[k] += td[k]; c[k] += sg[k];
            if (c[k] < O[k] - 1 && sg[k] < 0 || c[k] > O[k] + S[k] && sg[k] > 0) break;
        }
        // additive light sheets in front of the hit
        float a0, b0; int ax; if (ng && slab(o, d, triLo, triHi, &a0, &b0, &ax) && a0 < best) for (int i = 0; i < ng; i++) { Tri *g = &tri[i]; float e1[3], e2[3], pv[3], tv[3], qv[3]; for (int k = 0; k < 3; k++) { e1[k] = g->b[k] - g->a[k]; e2[k] = g->c[k] - g->a[k]; tv[k] = o[k] - g->a[k]; }
            pv[0] = d[1] * e2[2] - d[2] * e2[1]; pv[1] = d[2] * e2[0] - d[0] * e2[2]; pv[2] = d[0] * e2[1] - d[1] * e2[0]; float det = e1[0] * pv[0] + e1[1] * pv[1] + e1[2] * pv[2]; if (fabsf(det) < 1e-12f) continue;
            float u = (tv[0] * pv[0] + tv[1] * pv[1] + tv[2] * pv[2]) / det; if (u < 0 || u > 1) continue; qv[0] = tv[1] * e1[2] - tv[2] * e1[1]; qv[1] = tv[2] * e1[0] - tv[0] * e1[2]; qv[2] = tv[0] * e1[1] - tv[1] * e1[0];
            float v = (d[0] * qv[0] + d[1] * qv[1] + d[2] * qv[2]) / det; if (v < 0 || u + v > 1) continue; float tt = (e2[0] * qv[0] + e2[1] * qv[1] + e2[2] * qv[2]) / det; if (tt < tmin || tt >= best) continue; for (int k = 0; k < 3; k++) acc[k] += tr * g->col[k] * g->col[3]; }
        if (!hit) { float s[3]; sky(d, s); for (int k = 0; k < 3; k++) acc[k] += tr * s[k]; tr = 0; break; }
        float p[3]; for (int k = 0; k < 3; k++) p[k] = o[k] + d[k] * best;
        float sh = lum ? 1 : bright ? .98f : shadeAt(p, n) * dirs(n), al = col[3] > .97f ? 1 : col[3];
        for (int k = 0; k < 3; k++) acc[k] += tr * al * col[k] * sh;
        tr *= 1 - al; tmin = best + 1e-3f;
    }
    for (int k = 0; k < 3; k++) out[k] = acc[k];
}
static void *work(void *arg) {
    int id = (int) (long) arg; float cy = cosf(yaw), sy = sinf(yaw), cp = cosf(pit), sp = sinf(pit);
    float F[3] = {-sy * cp, -sp, cy * cp}, R[3] = {-cy, 0, -sy}, U[3] = {F[2] * R[1] - F[1] * R[2], F[0] * R[2] - F[2] * R[0], F[1] * R[0] - F[0] * R[1]}; U[0] = -U[0]; U[1] = -U[1]; U[2] = -U[2];
    if (U[1] < 0 && ortho <= 0) for (int k = 0; k < 3; k++) U[k] = -U[k];
    for (int y = id; y < H; y += 4) for (int x = 0; x < W; x++) { float sum[3] = {0, 0, 0};
        for (int s = 0; s < 4; s++) { float sx = (x + .25f + .5f * (s & 1)) / W * 2 - 1, sy2 = 1 - (y + .25f + .5f * (s >> 1)) / H * 2, o[3], d[3], c[3];
            if (ortho > 0) { o[0] = P[0] + sx * ortho * W / H; o[1] = clipy; o[2] = P[2] - sy2 * ortho; d[0] = 1e-5f; d[1] = -1; d[2] = 1e-5f; }
            else { float t = tanf(fov * M_PI / 360), l = 0; for (int k = 0; k < 3; k++) { o[k] = P[k]; d[k] = F[k] + R[k] * sx * t * W / H + U[k] * sy2 * t; l += d[k] * d[k]; } l = sqrtf(l); for (int k = 0; k < 3; k++) d[k] /= l; }
            trace(o, d, c); for (int k = 0; k < 3; k++) sum[k] += c[k]; }
        for (int k = 0; k < 3; k++) { float v = fminf(1, sum[k] / 4); img[(y * W + x) * 3 + k] = (unsigned char) (v * 255); } }
    return 0;
}
int main(int c, char **v) {
    FILE *f = fopen(v[1], "rb"); int h[6]; rd(h, 4, 6, f); nt = h[0]; nb = h[1]; ns = h[2]; ni = h[3]; nq = h[4]; ng = h[5]; rd(O, 4, 3, f); rd(S, 4, 3, f);
    tex = calloc(nt, sizeof *tex); for (int i = 0; i < nt; i++) { rd(&tex[i].w, 4, 2, f); tex[i].p = malloc(tex[i].w * tex[i].h * 4); rd(tex[i].p, 4, tex[i].w * tex[i].h, f); }
    box = malloc(sizeof *box * (nb + 1)); rd(box, sizeof *box, nb, f); st = malloc(sizeof *st * ns); rd(st, sizeof *st, ns, f); inst = malloc(sizeof *inst * (ni + 1)); rd(inst, sizeof *inst, ni, f);
    quad = malloc(sizeof *quad * (nq + 1)); rd(quad, sizeof *quad, nq, f); tri = malloc(sizeof *tri * (ng + 1)); rd(tri, sizeof *tri, ng, f); int n = S[0] * S[1] * S[2]; cell = malloc(n * 4); rd(cell, 4, n, f); lightv = malloc(n * 4); rd(lightv, 4, n, f); fclose(f);
    for (int k = 0; k < 3; k++) { triLo[k] = 1e9f; triHi[k] = -1e9f; for (int i = 0; i < ng; i++) { float a[3] = {tri[i].a[k], tri[i].b[k], tri[i].c[k]}; for (int j = 0; j < 3; j++) { if (a[j] < triLo[k]) triLo[k] = a[j]; if (a[j] > triHi[k]) triHi[k] = a[j]; } } }
    W = atoi(v[3]); H = atoi(v[4]); for (int k = 0; k < 3; k++) P[k] = atof(v[5 + k]); yaw = atof(v[8]) * M_PI / 180; pit = atof(v[9]) * M_PI / 180; fov = atof(v[10]); if (c > 11) { ortho = atof(v[11]); clipy = atof(v[12]); }
    img = malloc(W * H * 3); pthread_t th[4]; for (long i = 0; i < 4; i++) pthread_create(&th[i], 0, work, (void *) i); for (int i = 0; i < 4; i++) pthread_join(th[i], 0);
    FILE *o = fopen(v[2], "wb"); fprintf(o, "P6\n%d %d\n255\n", W, H); fwrite(img, 3, W * H, o); fclose(o); return 0;
}
