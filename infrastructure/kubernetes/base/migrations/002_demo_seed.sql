INSERT INTO portfolios
    (id, name, owner_name, base_currency, initial_cash, cash_balance)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Balanced Growth', 'Demo Investor', 'USD', 1000000, 1000000)
ON CONFLICT (id) DO NOTHING;

INSERT INTO securities (id, symbol, name, sector, currency)
VALUES
    ('22222222-2222-2222-2222-222222222221', 'SYNTECH', 'Synthetic Technology Fund', 'Technology', 'USD'),
    ('22222222-2222-2222-2222-222222222222', 'SYNFIN', 'Synthetic Financial Fund', 'Financials', 'USD'),
    ('22222222-2222-2222-2222-222222222223', 'SYNHLTH', 'Synthetic Healthcare Fund', 'Healthcare', 'USD'),
    ('22222222-2222-2222-2222-222222222224', 'SYNIND', 'Synthetic Industrial Fund', 'Industrials', 'USD'),
    ('22222222-2222-2222-2222-222222222225', 'SYNENGY', 'Synthetic Energy Fund', 'Energy', 'USD')
ON CONFLICT (id) DO NOTHING;

