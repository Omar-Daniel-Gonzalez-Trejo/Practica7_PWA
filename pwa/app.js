async function publicar() {

    const u = document.getElementById("usuario").value;
    const m = document.getElementById("mensaje").value;

    if (!u || !m) return;

    try {
        await fetch("/publicar", {
            method: "POST",
            headers: {"Content-Type": "application/x-www-form-urlencoded"},
            body: `usuario=${encodeURIComponent(u)}&mensaje=${encodeURIComponent(m)}`
        });

        // Opcional: limpiar campos
        document.getElementById("mensaje").value = "";

    } catch (e) {
        console.error("Error al enviar");
    }
}