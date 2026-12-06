ALTER TABLE pedido
MODIFY COLUMN status ENUM(
    'preparando',
    'pronto',
    'saiu para entrega',
    'entregue',
    'recebido',
    'cancelado'
) NOT NULL DEFAULT 'preparando';
