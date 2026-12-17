param(
    [string]$Output = "$PSScriptRoot/../../common/src/main/resources/assets/reverie_dreams/textures/environment/earth.png",
    [string]$Preview
)

Add-Type -AssemblyName System.Drawing
$image = [Drawing.Bitmap]::new(32, 32, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
$graphics = [Drawing.Graphics]::FromImage($image)
$graphics.SmoothingMode = [Drawing.Drawing2D.SmoothingMode]::None
$graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::None

function Fill-Shape([string]$Color, [int[]]$Coordinates) {
    $points = for ($i = 0; $i -lt $Coordinates.Length; $i += 2) {
        [Drawing.Point]::new($Coordinates[$i], $Coordinates[$i + 1])
    }
    $brush = [Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml($Color))
    try { $graphics.FillPolygon($brush, [Drawing.Point[]]$points) } finally { $brush.Dispose() }
}

try {
    # Authored on the native 32-pixel grid: Pacific/Asia-facing earth, limited colour bands.
    for ($y = 2; $y -lt 30; $y++) {
        for ($x = 2; $x -lt 30; $x++) {
            $color = if ($x -eq 2 -or $y -eq 2) { '#83CAE5' }
                elseif ($x -ge 26 -or $y -ge 27) { '#173D70' }
                elseif ($x -ge 22 -or $y -ge 24) { '#235C9B' }
                else { '#367FBA' }
            $image.SetPixel($x, $y, [Drawing.ColorTranslator]::FromHtml($color))
        }
    }

    Fill-Shape '#66965E' @(5,8, 8,6, 10,6, 10,5, 16,5, 17,7, 20,7, 21,9, 19,11, 17,11, 18,13, 16,14, 14,13, 13,15, 11,14, 10,12, 7,12, 7,10, 5,10)
    Fill-Shape '#A8AD72' @(6,8, 9,7, 12,7, 13,8, 16,8, 16,10, 14,11, 10,10, 9,11, 7,10)
    Fill-Shape '#86A56A' @(12,11, 15,11, 16,13, 14,13, 13,15, 12,14)
    Fill-Shape '#427A59' @(16,14, 18,15, 18,17, 20,18, 19,19, 17,18, 17,16, 16,16)
    Fill-Shape '#72A16A' @(21,10, 22,10, 22,12, 21,13, 20,13, 20,12)
    Fill-Shape '#426B50' @(18,19, 20,19, 20,20, 23,20, 23,21, 20,21, 18,20)
    Fill-Shape '#A59A65' @(20,22, 23,21, 25,23, 25,26, 23,27, 20,26, 19,24)
    Fill-Shape '#6F8559' @(23,22, 25,23, 25,26, 23,26, 22,24)

    # Connected cloud banks and polar ice; no random speckle or resampling.
    Fill-Shape '#EAF4F7' @(10,3, 13,2, 19,2, 21,4, 18,5, 14,4, 12,5, 10,4)
    Fill-Shape '#D5E8F1' @(4,13, 6,12, 9,13, 10,15, 13,16, 13,17, 10,17, 8,15, 5,15)
    Fill-Shape '#F4F8FA' @(4,13, 6,12, 8,13, 8,14, 5,14)
    Fill-Shape '#D5E8F1' @(22,7, 25,9, 26,12, 27,13, 27,16, 25,15, 24,12, 24,10, 22,9)
    Fill-Shape '#F4F8FA' @(24,10, 25,10, 26,13, 25,13, 24,12)
    Fill-Shape '#D5E8F1' @(7,21, 10,20, 13,21, 15,23, 17,23, 18,24, 15,25, 12,23, 9,22, 7,23)
    Fill-Shape '#EDF5F7' @(8,21, 10,20, 12,21, 12,22, 9,22)
    Fill-Shape '#B6D3E4' @(13,28, 17,27, 20,28, 21,29, 19,30, 13,30, 11,29)

    # Keep four square corners and an exact binary-alpha silhouette.
    for ($y = 0; $y -lt 32; $y++) {
        for ($x = 0; $x -lt 32; $x++) {
            if ($y -lt 2 -or $y -ge 30 -or $x -lt 2 -or $x -ge 30) {
                $image.SetPixel($x, $y, [Drawing.Color]::Transparent)
            }
        }
    }
    $resolvedOutput = [IO.Path]::GetFullPath($Output)
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($resolvedOutput)) | Out-Null
    $image.Save($resolvedOutput, [Drawing.Imaging.ImageFormat]::Png)
    if ($Preview) {
        $board = [Drawing.Bitmap]::new(512, 256)
        $boardGraphics = [Drawing.Graphics]::FromImage($board)
        try {
            $boardGraphics.Clear([Drawing.Color]::FromArgb(4, 6, 10))
            $boardGraphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
            $boardGraphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::Half
            $boardGraphics.DrawImage($image, 0, 0, 256, 256)
            $boardGraphics.DrawImage($image, 330, 100, 64, 64)
            $boardGraphics.DrawImage($image, 430, 116, 32, 32)
            $board.Save([IO.Path]::GetFullPath($Preview), [Drawing.Imaging.ImageFormat]::Png)
        } finally { $boardGraphics.Dispose(); $board.Dispose() }
    }
} finally { $graphics.Dispose(); $image.Dispose() }
