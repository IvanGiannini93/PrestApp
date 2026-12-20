-- B7: pagos parciales. Cada cuota guarda cuánto se pagó de ella (suma de sus pagos vigentes); lo que falta es
-- monto - monto_pagado. Una cuota queda PAGADA recién cuando monto_pagado = monto.
SET app.prestamista_id = '0';

ALTER TABLE cuotas ADD COLUMN monto_pagado NUMERIC(12, 2) NOT NULL DEFAULT 0;

-- Hasta ahora cada pago cubría la cuota entera.
UPDATE cuotas SET monto_pagado = monto WHERE estado = 'PAGADA';

ALTER TABLE cuotas ADD CONSTRAINT ck_cuotas_monto_pagado CHECK (monto_pagado >= 0 AND monto_pagado <= monto);
