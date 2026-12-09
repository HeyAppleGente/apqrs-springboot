(() => {
    const docType = document.querySelector('[name="tipoDocumento"]');
    const documentInput = document.querySelector('[data-document-input]');

    const sanitizeDocument = () => {
        if (!documentInput) return;
        const passport = docType && docType.value === '4';
        documentInput.pattern = passport ? '[A-Za-z0-9]{5,20}' : '[0-9]{5,20}';
        documentInput.inputMode = passport ? 'text' : 'numeric';
        documentInput.title = passport
            ? 'El pasaporte debe tener entre 5 y 20 letras o números.'
            : 'El documento debe tener entre 5 y 20 dígitos.';
        documentInput.value = passport
            ? documentInput.value.replace(/[^A-Za-z0-9]/g, '').slice(0, 20)
            : documentInput.value.replace(/\D/g, '').slice(0, 20);
    };

    document.querySelectorAll('[data-filter="letters"]').forEach((input) => {
        input.addEventListener('input', () => {
            input.value = input.value.normalize('NFC').replace(/[^\p{L}\p{M} '\-]/gu, '');
        });
    });

    document.querySelectorAll('[data-filter="digits"]').forEach((input) => {
        input.addEventListener('input', () => {
            input.value = input.value.replace(/\D/g, '');
        });
    });

    if (documentInput) {
        sanitizeDocument();
        documentInput.addEventListener('input', sanitizeDocument);
        if (docType) docType.addEventListener('change', sanitizeDocument);
    }

    document.querySelectorAll('[data-toggle-password]').forEach((button) => {
        const input = document.getElementById(button.dataset.togglePassword);
        if (!input) return;
        button.addEventListener('click', () => {
            const visible = input.type === 'password';
            input.type = visible ? 'text' : 'password';
            button.setAttribute('aria-pressed', String(visible));
            button.setAttribute('aria-label', visible ? 'Ocultar contraseña' : 'Mostrar contraseña');
        });
    });

    const password = document.getElementById('password');
    const confirmation = document.getElementById('confirmarPassword');
    if (password && confirmation) {
        const validateConfirmation = () => {
            const bothEmpty = !password.value && !confirmation.value;
            confirmation.setCustomValidity(
                bothEmpty || password.value === confirmation.value ? '' : 'Las contraseñas no coinciden.'
            );
        };
        password.addEventListener('input', validateConfirmation);
        confirmation.addEventListener('input', validateConfirmation);
    }
})();
