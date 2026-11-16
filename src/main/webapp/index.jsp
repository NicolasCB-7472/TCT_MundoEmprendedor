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
      <a class="header-link" href="#proposito">Conocé el proyecto <span>↗</span></a>
    </header>
    <main id="inicio">
      <section class="hero wrap">
        <div class="hero-copy">
          <div class="eyebrow"><span></span> UN MUNDO DE POSIBILIDADES</div>
          <h1>Las grandes ideas<br>merecen <em>avanzar.</em></h1>
          <p>Un espacio para conectar tus proyectos con una forma más simple de gestionar tus finanzas.</p>
          <a class="button" href="#proposito">Descubrí MundoEmprendedor <span>↗</span></a>
          <div class="hero-note"><span>✳</span> Pensado para acompañarte en cada paso.</div>
        </div>
        <div class="art" aria-hidden="true">
          <div class="orbit orbit-one"></div><div class="orbit orbit-two"></div>
          <div class="art-star">✳</div><div class="art-small">✦</div>
          <div class="card card-back"><span>UNA NUEVA MIRADA</span><div class="card-lines"><i></i><i></i><i></i><i></i><i></i></div><strong>Ideas que<br>crecen.</strong></div>
          <div class="card card-front"><div class="card-top"><span>✳</span><span>MUNDO<br>EMPRENDEDOR</span></div><div class="card-center">Tu próximo<br><em>gran paso.</em></div><div class="card-bottom"><span>HECHO PARA CRECER</span><span>↗</span></div></div>
          <div class="art-label"><span>↗</span> Todo empieza<br>con una idea.</div>
        </div>
      </section>
      <section class="purpose" id="proposito"><div class="wrap purpose-inner"><div><div class="eyebrow"><span></span> NUESTRO PROPÓSITO</div><h2>Una plataforma para<br><em>ir más lejos.</em></h2></div><p>MundoEmprendedor es un proyecto de sistema financiero que busca reunir cuentas, operaciones y productos en un mismo lugar, con claridad y confianza.</p><span class="purpose-mark" aria-hidden="true">✳</span></div></section>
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
