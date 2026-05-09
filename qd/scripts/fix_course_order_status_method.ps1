$path = 'D:\mycode\skillshare\skillshare\src\main\java\com\skillshare\service\impl\CourseOrderServiceImpl.java'
$lines = [System.Collections.Generic.List[string]](Get-Content -Path $path)

$start = -1
$end = -1
for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -match 'private String orderStatusText\(Integer status\)') {
        $start = $i
        continue
    }
    if ($start -ge 0 -and $lines[$i] -match '^\s*@Override\s*$') {
        $end = $i
        break
    }
}

if ($start -lt 0 -or $end -lt 0) {
    throw 'Could not locate orderStatusText block.'
}

$newBlockText = @'
    private String orderStatusText(Integer status) {
        if (status == null) {
            return "UNKNOWN";
        }
        switch (status) {
            case ORDER_STATUS_PENDING_PAYMENT:
                return "PENDING_PAYMENT";
            case ORDER_STATUS_PAID:
                return "PAID";
            case ORDER_STATUS_BOOKED:
                return "BOOKED";
            case ORDER_STATUS_CANCELLED:
                return "CANCELLED";
            case ORDER_STATUS_COMPLETED:
                return "COMPLETED";
            case ORDER_STATUS_REFUNDED:
                return "REFUNDED";
            default:
                return "UNKNOWN(" + status + ")";
        }
    }
'@

$newBlock = [string[]]($newBlockText -split "`r?`n")
$removeCount = $end - $start
$lines.RemoveRange($start, $removeCount)
$lines.InsertRange($start, $newBlock)

Set-Content -Path $path -Value $lines -Encoding UTF8
