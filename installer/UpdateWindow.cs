using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Threading;
using System.Threading.Tasks;
using System.Windows.Forms;

internal sealed class UpdateWindow : Form
{
    private readonly VehicleInstall install;
    private readonly int gamePid;
    private readonly string tag;
    private readonly Label status = new Label { Bounds = new Rectangle(22, 18, 386, 75) };

    internal UpdateWindow(VehicleInstall install, int gamePid, string tag)
    {
        if (!String.Equals(Assembly.GetExecutingAssembly().Location, install.Manager, StringComparison.OrdinalIgnoreCase))
            throw new IOException("Start the update from Vehicle in RuneLite.");
        this.install = install;
        this.gamePid = gamePid;
        this.tag = tag;

        Text = "Vehicle update";
        StartPosition = FormStartPosition.CenterScreen;
        Font = new Font("Segoe UI", 10);
        AutoScaleDimensions = new SizeF(96, 96);
        AutoScaleMode = AutoScaleMode.Dpi;
        ClientSize = new Size(430, 150);
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        ShowIcon = false;

        status.Text = "Vehicle " + tag + " will download and install when you close RuneLite. Keep this window open or minimize it.";
        var stop = new Button { Text = "Cancel update", Bounds = new Rectangle(270, 99, 138, 34) };
        stop.Click += (sender, e) => Close();
        Controls.Add(status);
        Controls.Add(stop);
        CancelButton = stop;
    }

    protected override async void OnShown(EventArgs e)
    {
        base.OnShown(e);
        using (var cancel = new CancellationTokenSource())
        {
            FormClosingEventHandler onClosing = (sender, args) => cancel.Cancel();
            FormClosing += onClosing;
            try
            {
                await WaitForGameExit(cancel.Token);
                cancel.Token.ThrowIfCancellationRequested();
                VehicleInstall.RequireClosed();
                status.Text = "Downloading and verifying Vehicle " + tag + " from GitHub. Keep RuneLite closed until the update finishes.";
                cancel.CancelAfter(TimeSpan.FromSeconds(60));
                await ReleaseUpdate.DownloadAndStart(install, tag, cancel.Token);
            }
            catch (OperationCanceledException)
            {
                if (!IsDisposed) Setup.ShowError(new IOException("Download timed out. Your installed version is unchanged."));
            }
            catch (Exception error)
            {
                if (!IsDisposed) Setup.ShowError(error);
            }
            finally
            {
                FormClosing -= onClosing;
                if (!IsDisposed) Close();
            }
        }
    }

    private async Task WaitForGameExit(CancellationToken cancel)
    {
        Process game;
        try { game = Process.GetProcessById(gamePid); }
        catch (ArgumentException) { return; } // RuneLite already closed.

        using (game)
        {
            if (game.ProcessName != "java" && game.ProcessName != "javaw")
                throw new IOException("Vehicle could not identify the RuneLite process.");
            while (!game.HasExited) await Task.Delay(1000, cancel);
        }
    }
}
