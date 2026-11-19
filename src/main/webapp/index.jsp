<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="MundoEmprendedor: una nueva forma de pensar tus finanzas.">
  <title>MundoEmprendedor | Tus ideas en movimiento</title>
  <link rel="stylesheet" href="estilos.css">
</head>
<body>
  <div class="page">
    <header class="header wrap">
      <a class="brand" href="#inicio" aria-label="MundoEmprendedor, inicio"><span class="brand-icon">m<span>✳</span></span><span>Mundo<span>Emprendedor</span></span></a>
      <a class="header-link" href="acceso">Iniciar sesión <span>↗</span></a>
    </header>
    <main id="inicio">
      <section class="hero wrap">
        <div class="hero-copy">
          <div class="eyebrow"><span></span> UN MUNDO DE POSIBILIDADES</div>
          <h1>Las grandes ideas<br>merecen <em>avanzar.</em></h1>
          <p>Un espacio para conectar tus proyectos con una forma más simple de gestionar tus finanzas.</p>
          <a class="button" href="registro">Quiero ser cliente <span>↗</span></a>
          <div class="hero-note"><span>✳</span> Pensado para acompañarte en cada paso.</div>
        </div>
        <div class="art" aria-hidden="true">
          <svg class="art-orbits" viewBox="0 0 520 520" fill="none" aria-hidden="true">
            <circle cx="260" cy="260" r="218" stroke="#dce8d0"/>
            <circle cx="260" cy="260" r="177" stroke="#dce8d0" stroke-dasharray="3 9"/>
            <path d="M57 345C99 404 177 443 260 443c97 0 178-49 216-121" stroke="#9fbe83" stroke-width="1.5" stroke-linecap="round"/>
            <circle cx="57" cy="345" r="5" fill="#b9d77a"/><circle cx="476" cy="322" r="5" fill="#b9d77a"/>
            <path d="M390 72l3.5 10.5L404 86l-10.5 3.5L390 100l-3.5-10.5L376 86l10.5-3.5L390 72z" fill="#c2dd83"/>
          </svg>
          <div class="art-star">✳</div><div class="art-small">✦</div>
          <div class="card card-back"><span>UNA NUEVA MIRADA</span><svg class="growth-chart" viewBox="0 0 205 155" fill="none" aria-hidden="true">
            <path d="M2 136H203M2 92H203M2 48H203" stroke="#b7d0a6" stroke-width="1"/>
            <path d="M9 120L50 101L86 109L128 70L160 76L196 29" stroke="#628f68" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
            <circle cx="196" cy="29" r="7" fill="#628f68"/><circle cx="196" cy="29" r="3" fill="#d5e8b4"/>
          </svg><strong>Ideas que<br>crecen.</strong></div>
          <div class="card card-front"><div class="card-top"><span>✳</span><span>MUNDO<br>EMPRENDEDOR</span></div><div class="card-center">Tu próximo<br><em>gran paso.</em></div><div class="card-bottom"><span>HECHO PARA CRECER</span><span>↗</span></div></div>
          <div class="art-label"><span>↗</span> Todo empieza<br>con una idea.</div>
        </div>
      </section>
      <section class="purpose" id="proposito"><div class="wrap purpose-inner"><div><div class="eyebrow"><span></span> NUESTRO PROPÓSITO</div><h2>Una plataforma para<br><em>ir más lejos.</em></h2></div><p>MundoEmprendedor es un proyecto de sistema financiero que busca reunir cuentas, operaciones y productos en un mismo lugar, con claridad y confianza.</p><svg class="purpose-illustration" viewBox="0 0 160 160" fill="none" aria-hidden="true">
        <circle cx="80" cy="80" r="70" fill="#d9e9c5"/>
        <circle cx="80" cy="80" r="55" stroke="#b9d2a5" stroke-dasharray="3 6"/>
        <path d="M80 119V62M80 93C80 75 64 67 51 69c0 17 11 27 29 27M80 79c0-17 14-28 30-28 0 17-11 30-30 30" stroke="#618d6b" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
        <path d="M57 120h46" stroke="#618d6b" stroke-width="3" stroke-linecap="round"/>
        <path d="M113 27l2.5 7.5L123 37l-7.5 2.5L113 47l-2.5-7.5L103 37l7.5-2.5L113 27z" fill="#96b85f"/>
      </svg></div></section>
    </main>
    <footer class="wrap footer"><span>© MundoEmprendedor <span class="footer-dot">·</span> Ideas en movimiento.</span><div class="status" role="status" aria-live="polite"><span id="luz" class="light checking"></span><span id="estado">Comprobando base de datos...</span></div></footer>
  </div>
  <script>
    async function comprobarBase() {
      const luz = document.getElementById('luz');
      const texto = document.getElementById('estado');
      try {
        const respuesta = await fetch('salud-db', { cache: 'no-store', signal: AbortSignal.timeout(8000) });
        const datos = await respuesta.json();
        if (!respuesta.ok || datos.estado !== 'disponible') throw new Error('No disponible');
        luz.className = 'light online'; texto.textContent = 'Base de datos conectada';
      } catch (_) {
        luz.className = 'light offline'; texto.textContent = 'Base de datos no disponible';
      }
    }
    comprobarBase();
    setInterval(comprobarBase, 30000);
  </script>
</body>
</html>
