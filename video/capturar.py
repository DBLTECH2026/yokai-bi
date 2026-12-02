"""Capturas reales del navegador para el video (Chrome sin ventana, 1920x1080).

Uso:  python video/capturar.py [vivo] [local] [github]
Guarda en video/crudo/navegador/. Las de página completa sirven para animar el desplazamiento.
"""
import asyncio
import sys
from pathlib import Path

from playwright.async_api import async_playwright

SALIDA = Path(__file__).resolve().parent / "crudo" / "navegador"
VIVO = "https://yokai.dbltech.tech"
LOCAL = "http://localhost:8081"
REPO = "https://github.com/DBLTECH2026/yokai-bi"
ESPERA = 4500


async def ir(pg, url, nombre, completa=False):
    await pg.goto(url)
    await pg.wait_for_timeout(ESPERA)
    await pg.screenshot(path=SALIDA / f"{nombre}.png")
    if completa:
        await pg.screenshot(path=SALIDA / f"{nombre}-completo.png", full_page=True)


async def vivo(ctx):
    pg = await ctx.new_page()
    await ir(pg, VIVO + "/", "vivo-01-resumen", completa=True)
    await pg.click(".filtro[data-filtro=juegos] .filtro-boton")
    await pg.wait_for_timeout(700)
    await pg.screenshot(path=SALIDA / "vivo-02-menu-juego.png")
    await pg.click(".filtro[data-filtro=juegos] .filtro-boton")
    await pg.click(".filtro[data-filtro=rapidos] .filtro-boton")
    await pg.wait_for_timeout(700)
    await pg.screenshot(path=SALIDA / "vivo-03-filtros-rapidos.png")
    await pg.click(".filtro[data-filtro=rapidos] .filtro-boton")
    await ir(pg, VIVO + "/?juegos=YW1#resumen", "vivo-04-yw1", completa=True)
    await pg.click("[data-destacado='0']")          # «Tribu más fuerte · YW1» → filtra Robusta y Valiente
    await pg.wait_for_timeout(ESPERA)
    await pg.screenshot(path=SALIDA / "vivo-05-yw1-tribus.png")
    await ir(pg, VIVO + "/#versus", "vivo-06-versus")
    await ir(pg, VIVO + "/?juegos=YW3#resumen", "vivo-07-yw3", completa=True)
    await ir(pg, VIVO + "/?juegos=YW3&rangos=S&elementos=Fuego#yokai", "vivo-08-combinados")
    await ir(pg, VIVO + "/#hallazgos", "vivo-09-hallazgos")
    await ir(pg, VIVO + "/#yokai", "vivo-10-galeria")
    await pg.close()


async def local(ctx):
    pg = await ctx.new_page()
    await ir(pg, LOCAL + "/", "local-01-resumen")
    await pg.click("[data-destacado='2']")          # un destacado aplica su filtro y se vuelve a pedir a la API
    await pg.wait_for_timeout(ESPERA)
    await pg.screenshot(path=SALIDA / "local-02-destacado.png")
    await pg.close()


async def github(ctx):
    pg = await ctx.new_page()
    await ir(pg, REPO, "gh-01-repo", completa=True)
    await ir(pg, REPO + "/tree/main/api/src/main/java/pe/yokaibi", "gh-02-paquetes")
    await ir(pg, REPO + "/blob/main/.gitignore", "gh-03-gitignore")
    await pg.close()


async def main():
    SALIDA.mkdir(parents=True, exist_ok=True)
    async with async_playwright() as p:
        b = await p.chromium.launch(channel="chrome")
        ctx = await b.new_context(viewport={"width": 1920, "height": 1080}, device_scale_factor=1, locale="es-PE")
        partes = set(sys.argv[1:]) or {"vivo", "local", "github"}
        if "vivo" in partes:
            await vivo(ctx)
        if "local" in partes:
            await local(ctx)
        if "github" in partes:
            await github(ctx)
        await b.close()
    print("\n".join(sorted(f.name for f in SALIDA.iterdir())))


asyncio.run(main())
