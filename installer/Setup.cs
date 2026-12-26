using System;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Threading;
using System.Windows.Forms;

[assembly: AssemblyTitle("Vehicle Setup")]
[assembly: AssemblyProduct(VehicleInstall.Product)]

internal sealed class Setup : Form
{
    private readonly VehicleInstall install;
    private static readonly Color Ink = Color.FromArgb(26, 34, 43);
    private static readonly Color Muted = Color.FromArgb(73, 85, 101);
    private static readonly Color Accent = Color.FromArgb(179, 47, 33);

    [STAThread]
    private static void Main()
    {
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        try
        {
            bool first;
            using (var mutex = new Mutex(true, @"Local\Vehicle.RuneLite.Setup", out first))
            {
                if (!first) throw new IOException("Vehicle Setup is already open.");
                var install = new VehicleInstall(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData));
                Application.Run(new Setup(install));
            }
        }
        catch (Exception error) { ShowError(error); }
    }

    private static void ShowError(Exception error)
    {
        MessageBox.Show(error.Message, "Vehicle Setup", MessageBoxButtons.OK, MessageBoxIcon.Error);
    }

    internal Setup(VehicleInstall target)
    {
        install = target;
        bool installed = install.Installed;
        Font = new Font("Segoe UI", 10);
        AutoScaleDimensions = new SizeF(96, 96);
        AutoScaleMode = AutoScaleMode.Dpi;
        ClientSize = new Size(550, 409);
        Text = "Vehicle Setup";
        StartPosition = FormStartPosition.CenterScreen;
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        MinimizeBox = false;
        ShowIcon = false;
        BackColor = Color.White;

        var header = new Panel { BackColor = Ink, Bounds = new Rectangle(0, 0, 550, 94) };
        Controls.Add(header);
        LabelAt(header, "Vehicle", 24, 10, 340, 45, 22, Color.White, true);
        LabelAt(header, "AE86 for RuneLite    /    v" + Assembly.GetExecutingAssembly().GetName().Version.ToString(3),
            26, 56, 480, 27, 10, Color.Gainsboro, false);
        header.Controls.Add(new Panel { BackColor = Color.FromArgb(224, 67, 43), Bounds = new Rectangle(0, 90, 550, 4) });

        LabelAt(this, installed ? "Manage Vehicle" : "Install for this Windows account", 24, 110, 504, 32, 13, Ink, true);
        LabelAt(this, "Close RuneLite first. Setup backs up the launcher settings, switches to JVM mode and loads a Java agent on every RuneLite launch.", 25, 150, 504, 55, 10, Muted, false);
        LabelAt(this, "This method is outside the Plugin Hub. Account safety is unverified. Removing the agent file by hand can stop RuneLite from opening.", 25, 207, 504, 62, 10, Accent, false);
        LabelAt(this, "Run setup again to repair or uninstall Vehicle.", 25, 269, 504, 27, 10, Ink, false);

        var detail = new LinkLabel {
            Text = "View files and launcher changes", LinkColor = Color.FromArgb(19, 79, 140),
            AutoSize = true, Location = new Point(25, 302)
        };
        detail.LinkClicked += (sender, e) => MessageBox.Show(this,
            "Setup stores a copy of itself, vehicle-agent.jar and settings-backup.json in\n" + install.Folder +
            "\n\nIt sets launchMode to JVM in\n" + install.Settings +
            "\n\nIt adds these Java options\n" + VehicleInstall.Assertions + "\n" + install.AgentArgument +
            "\n\nRemoving Vehicle restores the previous mode if still set to JVM and keeps unrelated launcher changes. " +
            "Setup does not change Jagex Launcher or handle your login.", "Vehicle changes",
            MessageBoxButtons.OK, MessageBoxIcon.Information);
        Controls.Add(detail);

        var footer = new Panel { BackColor = Color.FromArgb(243, 245, 247), Bounds = new Rectangle(0, 340, 550, 69) };
        Controls.Add(footer);
        if (installed) ActionButton(footer, "Uninstall", 24, false, (sender, e) => Apply(true));
        var cancel = ActionButton(footer, "Cancel", 282, false, (sender, e) => Close());
        CancelButton = cancel;
        ActionButton(footer, installed ? "Repair / update" : "Install Vehicle", 399, true, (sender, e) => Apply(false));
        ActiveControl = cancel;
    }

    private static void LabelAt(Control parent, string text, int x, int y, int w, int h, float size, Color color, bool bold)
    {
        parent.Controls.Add(new Label {
            Bounds = new Rectangle(x, y, w, h), ForeColor = color, Text = text, UseMnemonic = false,
            Font = new Font("Segoe UI", size, bold ? FontStyle.Bold : FontStyle.Regular)
        });
    }

    private static Button ActionButton(Control parent, string text, int x, bool primary, EventHandler action)
    {
        var button = new Button {
            Bounds = new Rectangle(x, 16, primary ? 126 : 105, 36),
            FlatStyle = FlatStyle.Flat, Text = text, BackColor = primary ? Accent : Color.White,
            ForeColor = primary ? Color.White : Ink
        };
        button.FlatAppearance.BorderColor = primary ? Accent : Color.LightGray;
        button.Click += action;
        parent.Controls.Add(button);
        return button;
    }

    private void Apply(bool remove)
    {
        try
        {
            VehicleInstall.RequireClosed();
            string message;
            if (remove)
            {
                bool missingBackup = !File.Exists(install.Backup);
                bool leftSetup = install.Remove();
                message = missingBackup
                    ? "Removed the Vehicle agent option. The original backup was missing, so the launch mode and assertion setting were left unchanged."
                    : "Vehicle has been removed. You can start RuneLite normally.";
                if (leftSetup) message += "\n\nYou can delete the remaining setup file after this window closes.";
            }
            else
            {
                install.Install(Assembly.GetExecutingAssembly());
                message = "Vehicle is installed. Choose RuneLite in the Jagex Launcher and click Play. Look for Vehicle in RuneLite's plugin list.\n\nFor repair or removal, run\n" + install.Manager;
            }
            MessageBox.Show(this, message, Text, MessageBoxButtons.OK, MessageBoxIcon.Information);
            Close();
        }
        catch (Exception error) { ShowError(error); }
    }
}
