// DriveEasy CRFMS client-side helpers

document.addEventListener('DOMContentLoaded', () => {
    // Live booking price breakdown calculator if booking form is present
    const vehicleSelect = document.getElementById('vehicleId');
    const pickupBranchSelect = document.getElementById('pickupBranchId');
    const returnBranchSelect = document.getElementById('returnBranchId');
    const pickupDateInput = document.getElementById('pickupDate');
    const returnDateInput = document.getElementById('returnDate');
    const withDriverCheckbox = document.getElementById('withDriver');
    const breakdownBox = document.getElementById('priceBreakdownBox');

    function updatePricePreview() {
        if (!vehicleSelect || !pickupDateInput || !returnDateInput || !breakdownBox) return;

        const selectedOption = vehicleSelect.options[vehicleSelect.selectedIndex];
        const rate = parseFloat(selectedOption?.getAttribute('data-rate') || '0');
        const pDate = pickupDateInput.value ? new Date(pickupDateInput.value) : null;
        const rDate = returnDateInput.value ? new Date(returnDateInput.value) : null;

        if (!rate || !pDate || !rDate || rDate <= pDate) {
            breakdownBox.style.display = 'none';
            return;
        }

        const days = Math.round((rDate - pDate) / (1000 * 60 * 60 * 24));
        const base = days * rate;
        const driverFee = (withDriverCheckbox && withDriverCheckbox.checked) ? days * 2000 : 0;
        const diffBranch = (pickupBranchSelect && returnBranchSelect && pickupBranchSelect.value && returnBranchSelect.value && pickupBranchSelect.value !== returnBranchSelect.value) ? 2000 : 0;
        const total = base + driverFee + diffBranch;
        const deposit = 10000;

        document.getElementById('pbDays').textContent = days;
        document.getElementById('pbBase').textContent = 'PKR ' + base.toLocaleString();
        document.getElementById('pbDriver').textContent = 'PKR ' + driverFee.toLocaleString();
        document.getElementById('pbBranch').textContent = 'PKR ' + diffBranch.toLocaleString();
        document.getElementById('pbDeposit').textContent = 'PKR ' + deposit.toLocaleString();
        document.getElementById('pbTotal').textContent = 'PKR ' + total.toLocaleString();
        breakdownBox.style.display = 'block';
    }

    if (vehicleSelect) {
        [vehicleSelect, pickupBranchSelect, returnBranchSelect, pickupDateInput, returnDateInput, withDriverCheckbox]
            .filter(Boolean)
            .forEach(el => el.addEventListener('change', updatePricePreview));
        updatePricePreview();
    }
});
