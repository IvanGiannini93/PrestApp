-- B7: con pagos parciales una cuota puede tener varios pagos vigentes. El índice único de V17 (uno por cuota) se va;
-- pagar de más lo impide ck_cuotas_monto_pagado (V28) y dos cobros simultáneos se serializan con el bloqueo del
-- préstamo y de la cuota (el segundo ve la cuota PAGADA y recibe 409).
DROP INDEX uq_pagos_cuota_vigente;
