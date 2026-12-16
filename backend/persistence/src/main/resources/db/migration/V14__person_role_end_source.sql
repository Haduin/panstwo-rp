-- Rola ministra: ELI postanowienia Prezydenta, które rolę zamyka (odwołanie albo powołanie nowego premiera).
-- Osobno od end_reason, które u posłów jest opisem przyczyny wygaśnięcia mandatu z API Sejmu.
ALTER TABLE person_role ADD COLUMN end_source text;
