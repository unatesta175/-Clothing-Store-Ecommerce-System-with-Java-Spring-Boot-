-- Step 1: Update all Payment statuses from "Failed" or NULL to "Unpaid"
UPDATE payments 
SET status = 'Unpaid' 
WHERE status = 'Failed' OR status IS NULL OR status = '';

-- Step 2: Update Order statuses from "Failed" or NULL to "Unpaid" 
UPDATE orders 
SET status = 'Unpaid' 
WHERE status = 'Failed' OR status IS NULL OR status = '';

-- Step 3: Set orders with completed payments to "Processing"
UPDATE orders 
SET status = 'Processing' 
WHERE status = 'Unpaid'
  AND EXISTS (
    SELECT 1 FROM payments p 
    WHERE p.order_id = orders.id 
    AND p.status = 'Completed'
  );

-- Step 4: Set orders with unpaid/failed payments to "Cancelled"
UPDATE orders 
SET status = 'Cancelled' 
WHERE status = 'Unpaid'
  AND EXISTS (
    SELECT 1 FROM payments p 
    WHERE p.order_id = orders.id 
    AND p.status = 'Unpaid'
  );
